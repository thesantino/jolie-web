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
import jolie.net.ext.CommListenerFactory;
import jolie.net.ext.CommProtocolFactory;
import jolie.net.ports.InputPort;

/**
 * The browser's factory of {@code socket://} listeners. JolieCompatPlugin substitutes it for
 * {@code SocketListenerFactory} wherever the latter is constructed; it has the same constructor, so
 * the interpreter creates it as usual. Each listener is a {@link BrowserListener}, which listens on
 * a port of the virtual network.
 *
 * @author Santino Paja
 */
public class BrowserListenerFactory extends CommListenerFactory {
	/**
	 * Constructor.
	 *
	 * @param commCore the CommCore of the interpreter
	 */
	public BrowserListenerFactory( CommCore commCore ) {
		super( commCore );
	}

	/**
	 * Creates the listener of an input port.
	 *
	 * @param interpreter the interpreter the port belongs to
	 * @param protocolFactory creates the protocol of each accepted channel
	 * @param inputPort the input port to listen for
	 * @return the new listener
	 * @throws IOException if the port of the location is already in use
	 */
	@Override
	public CommListener createListener( Interpreter interpreter, CommProtocolFactory protocolFactory,
		InputPort inputPort )
		throws IOException {
		return new BrowserListener( interpreter, protocolFactory, inputPort );
	}
}
