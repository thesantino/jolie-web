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
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.function.Consumer;

/**
 * A one-directional, in-memory byte stream with blocking reads: what one side writes to
 * {@link #out}, the other side reads from {@link #in}. It is the building block of the worker's
 * standard input and of the virtual network connections.
 *
 * Reads block with {@code wait()}, which TeaVM turns into a suspension of the reading thread, so
 * the other threads of the worker (and the JavaScript event loop that delivers new data) keep
 * running.
 *
 * A pipe is used in one of two ways:
 * <ul>
 * <li>incoming: data arriving from outside (e.g., a message from another worker) is passed to
 * {@link #feed}, and Java code reads it from {@link #in};</li>
 * <li>outgoing: a sink is set with {@link #setSink}, and whatever Java code writes to {@link #out}
 * is handed to the sink (e.g., sent to another worker) instead of being buffered.</li>
 * </ul>
 *
 * @author Santino Paja
 */
public final class BytePipe {
	/*
	 * Buffered data, in the order it was written. Only the first chunk may be partially read, up to
	 * offset.
	 */
	private final ArrayDeque< byte[] > chunks = new ArrayDeque<>();
	private int offset;
	private int available;
	private boolean closed;

	/*
	 * Run once when the pipe becomes readable (see whenReady). Only one listener is kept: a pipe has a
	 * single reader.
	 */
	private Runnable readyListener;

	/*
	 * For outgoing pipes: where writes go, and what to run when the pipe is closed (see setSink).
	 */
	private Consumer< byte[] > sink;
	private Runnable onClose;

	/**
	 * The reading side. Reads block until data is available, and return -1 once the pipe is closed and
	 * all buffered data has been read. Closing it closes the whole pipe.
	 */
	public final InputStream in = new InputStream() {
		@Override
		public int read()
			throws IOException {
			byte[] one = new byte[ 1 ];
			int n = take( one, 0, 1 );
			return n < 0 ? -1 : one[ 0 ] & 0xff;
		}

		@Override
		public int read( byte[] b, int off, int len )
			throws IOException {
			return len == 0 ? 0 : take( b, off, len );
		}

		@Override
		public int available() {
			return BytePipe.this.available();
		}

		@Override
		public void close() {
			BytePipe.this.close();
		}
	};

	/**
	 * The writing side. Writes never block; they fail with an {@link IOException} once the pipe is
	 * closed. Closing it closes the whole pipe.
	 */
	public final OutputStream out = new OutputStream() {
		@Override
		public void write( int b )
			throws IOException {
			put( new byte[] { (byte) b }, 0, 1 );
		}

		@Override
		public void write( byte[] b, int off, int len )
			throws IOException {
			put( b, off, len );
		}

		@Override
		public void close() {
			BytePipe.this.close();
		}
	};

	/*
	 * Appends data to the pipe, or hands it to the sink if one is set, and wakes up the reader.
	 */
	private synchronized void put( byte[] b, int off, int len )
		throws IOException {
		if( closed ) {
			throw new IOException( "pipe closed" );
		}
		if( len == 0 ) {
			return;
		}
		if( sink != null ) {
			sink.accept( Arrays.copyOfRange( b, off, off + len ) );
			return;
		}
		chunks.add( Arrays.copyOfRange( b, off, off + len ) );
		available += len;
		notifyAll();
		Runnable l = takeListener();
		if( l != null ) {
			l.run();
		}
	}

	/*
	 * Reads up to len bytes, waiting until at least one is available. Returns -1 at the end of the
	 * stream.
	 */
	private synchronized int take( byte[] b, int off, int len )
		throws IOException {
		while( available == 0 ) {
			if( closed ) {
				return -1;
			}
			try {
				wait();
			} catch( InterruptedException e ) {
				Thread.currentThread().interrupt();
				throw new InterruptedIOException( "interrupted while reading from a pipe" );
			}
		}
		int copied = 0;
		while( copied < len && !chunks.isEmpty() ) {
			byte[] c = chunks.peekFirst();
			int n = Math.min( len - copied, c.length - offset );
			System.arraycopy( c, offset, b, off + copied, n );
			copied += n;
			offset += n;
			if( offset == c.length ) {
				chunks.removeFirst();
				offset = 0;
			}
		}
		available -= copied;
		return copied;
	}

	/**
	 * Returns the number of bytes that can be read without blocking.
	 *
	 * @return the number of bytes that can be read without blocking
	 */
	public synchronized int available() {
		return available;
	}

	/**
	 * Returns {@code true} if the pipe has been closed.
	 *
	 * @return {@code true} if the pipe has been closed
	 */
	public synchronized boolean isClosed() {
		return closed;
	}

	/**
	 * Returns {@code true} if the pipe has been closed and all its data has been read.
	 *
	 * @return {@code true} if the pipe has been closed and all its data has been read
	 */
	public synchronized boolean drained() {
		return closed && available == 0;
	}

	/**
	 * Closes the pipe. The reader still gets the buffered data, then the end of the stream; writers get
	 * an {@link IOException}. The first call also runs the close action set with {@link #setSink}.
	 * Further calls have no effect.
	 */
	public synchronized void close() {
		boolean first = !closed;
		closed = true;
		notifyAll();
		Runnable l = takeListener();
		if( l != null ) {
			l.run();
		}
		if( first && onClose != null ) {
			Runnable r = onClose;
			onClose = null;
			r.run();
		}
	}

	/**
	 * Checks whether the pipe can be read without blocking (it has data, or it is closed). If it
	 * cannot, the given action is stored and run once, as soon as it can. This lets a caller wait for
	 * data without blocking a thread. A later call replaces an action that has not run yet.
	 *
	 * @param r the action to run when the pipe becomes readable
	 * @return {@code true} if the pipe is already readable, in which case the action is not stored
	 */
	public synchronized boolean whenReady( Runnable r ) {
		if( available > 0 || closed ) {
			return true;
		}
		readyListener = r;
		return false;
	}

	private Runnable takeListener() {
		Runnable l = readyListener;
		readyListener = null;
		return l;
	}

	/**
	 * Makes this an outgoing pipe: from now on, every write is handed to the sink instead of being
	 * buffered. Call it before anything is written, since data already buffered stays in the pipe.
	 *
	 * @param sink receives a copy of the bytes of every write
	 * @param onClose run once, when the pipe is first closed
	 */
	public synchronized void setSink( Consumer< byte[] > sink, Runnable onClose ) {
		this.sink = sink;
		this.onClose = onClose;
	}

	/**
	 * Delivers data that arrived from outside to the reader of an incoming pipe. Data arriving after
	 * the pipe has been closed is dropped.
	 *
	 * @param b the received bytes
	 */
	public void feed( byte[] b ) {
		try {
			put( b, 0, b.length );
		} catch( IOException e ) {
			// The pipe is closed: nobody will read the data
		}
	}
}
