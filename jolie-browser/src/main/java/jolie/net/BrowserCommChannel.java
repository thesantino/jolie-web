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

package jolie.net;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import jolie.Interpreter;
import jolie.compat.net.BytePipe;
import jolie.net.ports.InputPort;
import jolie.net.protocols.CommProtocol;

/**
 * The browser's replacement of {@code SocketCommChannel}: a streaming channel over a connection of
 * the virtual network, that is, two {@link BytePipe}s, one per direction. The protocol reads and
 * writes the pipes as it would read and write a socket.
 *
 * On the JVM, CommCore watches socket channels with a selector and schedules a receive when data
 * arrives. There are no selectors in the browser: instead, the channel registers a callback on its
 * incoming pipe, which schedules the receive as soon as data (or the end of the stream) arrives.
 *
 * @author Santino Paja
 */
public class BrowserCommChannel extends StreamingCommChannel implements PollableCommChannel {
	private final BytePipe inPipe;
	private final BytePipe outPipe;
	private final InputStream istream;
	private final OutputStream ostream;

	/**
	 * Constructor.
	 *
	 * @param inPipe the pipe this side reads
	 * @param outPipe the pipe this side writes
	 * @param location the location of the channel
	 * @param protocol the protocol of the channel
	 * @throws IOException declared by the superclass constructor
	 */
	public BrowserCommChannel( BytePipe inPipe, BytePipe outPipe, URI location, CommProtocol protocol )
		throws IOException {
		super( location, protocol );
		this.inPipe = inPipe;
		this.outPipe = outPipe;
		this.istream = inPipe.in;
		// Buffered, so that a message goes to the peer in one piece when the send is flushed
		this.ostream = new BufferedOutputStream( outPipe.out );
		// Keep the connection open after each message, as the socket channel does
		setToBeClosed( false );
	}

	/**
	 * Receives a message. When the peer has closed the connection and all its data has been read, the
	 * channel is closed and a ChannelClosingException tells the caller that no message will come.
	 */
	@Override
	protected CommMessage recvImpl()
		throws IOException {
		if( inPipe.drained() ) {
			closeImpl();
			throw new ChannelClosingException( "connection closed by peer" );
		}
		try {
			return protocol().recv( istream, ostream );
		} catch( IOException | RuntimeException e ) {
			// The protocol may fail because the peer closed the connection in the middle of a message
			if( inPipe.drained() ) {
				closeImpl();
				throw new ChannelClosingException( "connection closed by peer" );
			}
			throw e;
		}
	}

	@Override
	protected void sendImpl( CommMessage message )
		throws IOException {
		protocol().send( ostream, message, istream );
		ostream.flush();
	}

	/**
	 * Returns {@code true} if a receive would not block: there is data to read, or the connection has
	 * been closed, so that the receiver can observe the end of the stream.
	 */
	@Override
	public boolean isReady() {
		return inPipe.available() > 0 || inPipe.isClosed();
	}

	/**
	 * Makes the channel wait for the next incoming message: a receive is scheduled on CommCore as soon
	 * as the incoming pipe becomes readable, or at once if it already is. This is where the browser
	 * build replaces the selector of the JVM.
	 */
	@Override
	protected void disposeForInputImpl()
		throws IOException {
		final CommCore core = Interpreter.getInstance().commCore();
		final InputPort port = parentInputPort();
		Runnable schedule = () -> core.scheduleReceive( this, port );
		if( inPipe.whenReady( schedule ) ) {
			schedule.run();
		}
	}

	/**
	 * Not supported: a channel of the virtual network is not duplicated.
	 *
	 * @throws UnsupportedOperationException always
	 */
	@Override
	public CommChannel createDuplicate() {
		throw new UnsupportedOperationException( "duplicate of a virtual socket channel" );
	}

	/*
	 * The channel stays open while there is data to read, even after the peer has closed its side.
	 */
	@Override
	protected boolean isOpenImpl() {
		return !inPipe.drained();
	}

	/*
	 * Closes both directions. In bridged mode, closing the outgoing pipe also releases the connection's
	 * handle and tells the peer (see VirtualNetwork).
	 */
	@Override
	protected void closeImpl() {
		inPipe.close();
		outPipe.close();
	}
}
