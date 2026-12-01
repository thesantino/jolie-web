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
import java.net.URI;
import java.net.URISyntaxException;
import jolie.compat.net.VirtualNetwork;
import jolie.net.ext.CommChannelFactory;
import jolie.net.ports.OutputPort;
import jolie.net.protocols.CommProtocol;

/**
 * The browser's factory of {@code socket://} output channels. JolieCompatPlugin substitutes it for
 * {@code SocketCommChannelFactory} wherever the latter is constructed; it has the same constructor,
 * so the interpreter creates it as usual.
 *
 * A channel is a connection of the virtual network ({@link VirtualNetwork}), wrapped in a
 * {@link BrowserCommChannel}. The host of the location decides where the connection goes: a program
 * on this page, a program on another node, or a TCP host reached through the relay.
 *
 * @author Santino Paja
 */
public class BrowserChannelFactory extends CommChannelFactory {
	/**
	 * Constructor.
	 *
	 * @param commCore the CommCore of the interpreter
	 */
	public BrowserChannelFactory( CommCore commCore ) {
		super( commCore );
	}

	/**
	 * Opens a channel to a location.
	 *
	 * @param location the location, e.g. {@code socket://localhost:8000}
	 * @param port the output port the channel is for
	 * @return the new channel
	 * @throws IOException if the location cannot be reached, or the port's protocol cannot be created
	 */
	@Override
	public CommChannel createChannel( URI location, OutputPort port )
		throws IOException {
		/*
		 * The protocol is created before connecting, so that a failure here does not leave an open
		 * connection that nobody uses or closes.
		 */
		CommProtocol protocol;
		try {
			protocol = port.getProtocol();
		} catch( URISyntaxException e ) {
			throw new IOException( e );
		}
		VirtualNetwork.Connection c = VirtualNetwork.connect( location.getHost(), location.getPort() );
		return new BrowserCommChannel( c.toClient, c.toServer, location, protocol );
	}
}
