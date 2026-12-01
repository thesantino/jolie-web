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

import java.io.IOException;
import jolie.Interpreter;
import jolie.compat.net.VirtualNetwork;
import jolie.net.ext.CommProtocolFactory;
import jolie.net.ports.InputPort;

/**
 * The browser's replacement of {@code SocketListener}: listens for the {@code socket://} location
 * of an input port on the virtual network, and turns every accepted connection into a
 * {@link BrowserCommChannel}. It is structured like the original: the constructor takes the port,
 * and the listener's thread accepts connections until the listener is shut down.
 *
 * @author Santino Paja
 */
public class BrowserListener extends CommListener {
	private final int port;
	private final VirtualNetwork.Queue queue;

	/**
	 * Creates the listener and starts listening on the port of the input port's location. Only the port
	 * matters: a program can only listen on its own node.
	 *
	 * @param interpreter the interpreter the port belongs to
	 * @param protocolFactory creates the protocol of each accepted channel
	 * @param inputPort the input port to listen for
	 * @throws IOException if the port is already in use
	 */
	public BrowserListener( Interpreter interpreter, CommProtocolFactory protocolFactory, InputPort inputPort )
		throws IOException {
		super( interpreter, protocolFactory, inputPort );
		this.port = inputPort.location().getPort();
		this.queue = VirtualNetwork.listen( port );
	}

	/**
	 * Releases the port. The accepting thread then sees the queue closed and ends.
	 */
	@Override
	public void onShutdown() {
		VirtualNetwork.unlisten( port );
	}

	/**
	 * Accepts connections until the listener is shut down. Each one becomes a channel of the input
	 * port, on which CommCore schedules a receive. As in the original, an I/O error is logged and ends
	 * the listener.
	 */
	@Override
	public void run() {
		try {
			VirtualNetwork.Connection c;
			while( (c = queue.accept()) != null ) {
				CommChannel channel = new BrowserCommChannel(
					c.toServer, c.toClient, inputPort().location(), createProtocol() );
				channel.setParentInputPort( inputPort() );
				interpreter().commCore().scheduleReceive( channel, inputPort() );
			}
		} catch( IOException e ) {
			interpreter().logWarning( e );
		}
	}
}
