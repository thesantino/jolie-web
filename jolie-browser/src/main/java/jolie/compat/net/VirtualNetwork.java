/*
 * Copyright (C) 2026 Santino Paja
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA 02110-1301  USA
 */

package jolie.compat.net;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * The implementation of {@code socket://} locations in the browser: listening on ports, accepting
 * and opening connections. Each connection is a pair of {@link BytePipe}s, one per direction.
 *
 * It works in one of two modes:
 * <ul>
 * <li>without the bridge, all programs run in the same JavaScript context, and listeners and
 * connections are paired here, by port;</li>
 * <li>with the bridge, enabled by worker.js, each program runs in its own worker. Listening and
 * connecting go through worker.js ({@link NetJs}): the page pairs connections between its workers,
 * and the relay connects to other pages, other machines and real TCP hosts. Each bridged connection
 * is a numeric handle, and its bytes travel as binary strings, one character per byte.</li>
 * </ul>
 *
 * In bridged mode, requests to worker.js are asynchronous: the calling thread waits until the
 * answer arrives through {@link #listenResult} or {@link #connectResult}. Waiting suspends only
 * that thread, so the worker keeps processing messages, including the answer itself.
 *
 * @author Santino Paja
 */
public final class VirtualNetwork {
	private VirtualNetwork() {}

	/**
	 * A connection: the bytes the client sends to the server, and those the server sends back.
	 */
	public static final class Connection {
		/** Written by the client, read by the server. */
		public final BytePipe toServer = new BytePipe();
		/** Written by the server, read by the client. */
		public final BytePipe toClient = new BytePipe();
	}

	/**
	 * The connections waiting to be accepted on a listening port.
	 */
	public static final class Queue {
		private final ArrayDeque< Connection > pending = new ArrayDeque<>();
		private boolean closed;

		synchronized void offer( Connection c ) {
			pending.add( c );
			notifyAll();
		}

		/**
		 * Waits for the next connection to the port.
		 *
		 * @return the next connection, or {@code null} if the port has been closed or the thread has been
		 *         interrupted
		 */
		public synchronized Connection accept() {
			while( pending.isEmpty() ) {
				if( closed ) {
					return null;
				}
				try {
					wait();
				} catch( InterruptedException e ) {
					Thread.currentThread().interrupt();
					return null;
				}
			}
			return pending.removeFirst();
		}

		/**
		 * Closes the queue: threads waiting in {@link #accept()} return {@code null}.
		 */
		public synchronized void close() {
			closed = true;
			notifyAll();
		}
	}

	/*
	 * A request sent to worker.js, waiting for its answer.
	 */
	private static final class Pending {
		boolean done;
		boolean ok;
		Connection conn;
	}

	private static final Map< Integer, Queue > LISTENERS = new HashMap<>();
	/* For each bridged connection handle, the pipe that receives the data arriving on it. */
	private static final Map< Integer, BytePipe > PIPES = new HashMap<>();
	private static final Map< Integer, Pending > PENDING = new HashMap<>();
	private static int nextId = 1;
	private static boolean bridged;

	/**
	 * Enables the bridge: from now on, ports and connections go through worker.js. Called by worker.js
	 * (through JolieJS) before any program starts.
	 */
	public static synchronized void enableBridge() {
		bridged = true;
	}

	/**
	 * Listens on a port of this program's node. The host part of the location is not needed: a program
	 * can only listen on its own node.
	 *
	 * @param port the port to listen on
	 * @return the queue of incoming connections
	 * @throws IOException if the port is already in use, here or by another program of the page
	 */
	public static Queue listen( int port )
		throws IOException {
		Queue q = new Queue();
		boolean useBridge;
		/*
		 * The port is reserved before asking worker.js, so that two concurrent listen calls on the same
		 * port cannot both succeed while the first one is waiting for its answer.
		 */
		synchronized( VirtualNetwork.class ) {
			if( LISTENERS.containsKey( port ) ) {
				throw new IOException( "port already in use: " + port );
			}
			LISTENERS.put( port, q );
			useBridge = bridged;
		}
		if( useBridge ) {
			Pending p = new Pending();
			NetJs.listen( port, register( p ) );
			try {
				await( p );
			} catch( IOException e ) {
				release( port, q );
				throw e;
			}
			if( !p.ok ) {
				release( port, q );
				throw new IOException( "port already in use: " + port );
			}
		}
		return q;
	}

	private static synchronized void release( int port, Queue q ) {
		LISTENERS.remove( port, q );
	}

	/**
	 * Called by worker.js (through JolieJS) with the answer to a listen request.
	 *
	 * @param id the identifier of the request
	 * @param ok {@code 1} if the port is now listening, {@code 0} if another program uses it
	 */
	public static void listenResult( int id, int ok ) {
		Pending p;
		synchronized( VirtualNetwork.class ) {
			p = PENDING.remove( id );
		}
		if( p == null ) {
			return;
		}
		synchronized( p ) {
			p.ok = ok != 0;
			p.done = true;
			p.notifyAll();
		}
	}

	/**
	 * Stops listening on a port. Threads waiting for connections on it are released.
	 *
	 * @param port the port to release
	 */
	public static synchronized void unlisten( int port ) {
		Queue q = LISTENERS.remove( port );
		if( q != null ) {
			q.close();
			if( bridged ) {
				NetJs.unlisten( port );
			}
		}
	}

	/**
	 * Opens a connection. Without the bridge the host is ignored, since all programs share this
	 * context; with the bridge, worker.js decides the route from the host (see {@link NetJs#connect}).
	 *
	 * @param host the host, as written in the socket:// location
	 * @param port the port
	 * @return the new connection
	 * @throws IOException if nothing listens on the port, or the host cannot be reached
	 */
	public static Connection connect( String host, int port )
		throws IOException {
		if( bridged ) {
			return connectBridged( host, port );
		}
		Queue q;
		synchronized( VirtualNetwork.class ) {
			q = LISTENERS.get( port );
		}
		if( q == null ) {
			throw new ConnectException( "Connection refused" );
		}
		Connection c = new Connection();
		q.offer( c );
		return c;
	}

	/**
	 * Opens a connection to a port of this node. Kept for callers written before node names existed.
	 *
	 * @param port the port
	 * @return the new connection
	 * @throws IOException if nothing listens on the port
	 */
	public static Connection connect( int port )
		throws IOException {
		return connect( "localhost", port );
	}

	private static Connection connectBridged( String host, int port )
		throws IOException {
		Pending p = new Pending();
		NetJs.connect( host == null ? "localhost" : host, port, register( p ) );
		await( p );
		if( p.conn == null ) {
			throw new ConnectException( "Connection refused" );
		}
		return p.conn;
	}

	/*
	 * Registers a request to worker.js and returns the identifier its answer will carry.
	 */
	private static synchronized int register( Pending p ) {
		int id = nextId++;
		PENDING.put( id, p );
		return id;
	}

	private static void await( Pending p )
		throws IOException {
		synchronized( p ) {
			while( !p.done ) {
				try {
					p.wait();
				} catch( InterruptedException e ) {
					Thread.currentThread().interrupt();
					throw new InterruptedIOException( "interrupted while waiting for the network" );
				}
			}
		}
	}

	/*
	 * Connects a new Connection to the bridged connection with handle h. Data arriving on h goes to the
	 * pipe this side reads; what this side writes is sent on h. Closing the pipe this side writes
	 * closes the whole connection, as closing a socket does: h is released, the pipe this side reads is
	 * closed, and worker.js tells the peer.
	 *
	 * The sink is set outside the lock of this class, because closing the pipe runs the close action,
	 * which takes that lock: holding the two locks in both orders could deadlock.
	 */
	private static Connection wire( int h, boolean serverSide ) {
		Connection c = new Connection();
		BytePipe in = serverSide ? c.toServer : c.toClient;
		BytePipe out = serverSide ? c.toClient : c.toServer;
		synchronized( VirtualNetwork.class ) {
			PIPES.put( h, in );
		}
		out.setSink( b -> NetJs.send( h, encode( b ) ), () -> {
			forget( h );
			NetJs.close( h );
		} );
		return c;
	}

	/*
	 * Releases a handle closed by this side, so that its pipe does not stay in PIPES: worker.js only
	 * calls closed() for connections closed by the peer.
	 */
	private static void forget( int h ) {
		BytePipe pipe;
		synchronized( VirtualNetwork.class ) {
			pipe = PIPES.remove( h );
		}
		if( pipe != null ) {
			pipe.close();
		}
	}

	/**
	 * Called by worker.js (through JolieJS) with the answer to a connect request.
	 *
	 * @param id the identifier of the request
	 * @param h the handle of the new connection, or {@code 0} if it could not be opened
	 */
	public static void connectResult( int id, int h ) {
		Pending p;
		synchronized( VirtualNetwork.class ) {
			p = PENDING.remove( id );
		}
		if( p == null ) {
			return;
		}
		Connection conn = h != 0 ? wire( h, false ) : null;
		synchronized( p ) {
			p.conn = conn;
			p.done = true;
			p.notifyAll();
		}
	}

	/**
	 * Called by worker.js (through JolieJS) when a peer opens a connection to one of our ports. If
	 * nothing listens on the port any more, the connection is closed.
	 *
	 * @param port the port the peer connected to
	 * @param h the handle of the new connection
	 */
	public static void incoming( int port, int h ) {
		Queue q;
		synchronized( VirtualNetwork.class ) {
			q = LISTENERS.get( port );
		}
		if( q == null ) {
			NetJs.close( h );
			return;
		}
		q.offer( wire( h, true ) );
	}

	/**
	 * Called by worker.js (through JolieJS) when data arrives on a connection. Data for a handle that
	 * has already been closed here is dropped.
	 *
	 * @param h the handle of the connection
	 * @param s the received bytes, one character per byte
	 */
	public static void data( int h, String s ) {
		BytePipe pipe;
		synchronized( VirtualNetwork.class ) {
			pipe = PIPES.get( h );
		}
		if( pipe != null ) {
			pipe.feed( decode( s ) );
		}
	}

	/**
	 * Called by worker.js (through JolieJS) when the peer closes a connection: this side reads the data
	 * still buffered, then the end of the stream.
	 *
	 * @param h the handle of the connection
	 */
	public static void closed( int h ) {
		forget( h );
	}

	private static String encode( byte[] b ) {
		StringBuilder sb = new StringBuilder( b.length );
		for( byte x : b ) {
			sb.append( (char) (x & 0xff) );
		}
		return sb.toString();
	}

	private static byte[] decode( String s ) {
		byte[] b = new byte[ s.length() ];
		for( int i = 0; i < b.length; i++ ) {
			b[ i ] = (byte) s.charAt( i );
		}
		return b;
	}
}
