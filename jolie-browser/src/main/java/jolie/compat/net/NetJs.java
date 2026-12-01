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

import org.teavm.jso.JSBody;

/**
 * The calls from Java into the network layer of worker.js ({@code self.jolieNet}), which connects
 * the programs of the same page through the page itself, and the programs of other pages and
 * machines through the relay.
 *
 * All the calls return immediately. Their results come back asynchronously, as calls from worker.js
 * to the exported methods of JolieJS ({@code netListenResult}, {@code netConnectResult},
 * {@code netIncoming}, {@code netData}, {@code netClosed}), which pass them to
 * {@link VirtualNetwork}. Requests are matched with their results by an identifier chosen by the
 * caller, and connections are identified by a numeric handle chosen by worker.js.
 *
 * These methods must only be called after worker.js has defined {@code self.jolieNet}, that is,
 * after it has called {@code netEnable}.
 *
 * @author Santino Paja
 */
public final class NetJs {
	private NetJs() {}

	/**
	 * Asks to listen on a port. The answer arrives through {@code netListenResult}.
	 *
	 * @param port the port to listen on
	 * @param id the identifier of the request
	 */
	@JSBody( params = { "port", "id" }, script = "self.jolieNet.listen(port, id);" )
	public static native void listen( int port, int id );

	/**
	 * Stops listening on a port. There is no answer.
	 *
	 * @param port the port to release
	 */
	@JSBody( params = "port", script = "self.jolieNet.unlisten(port);" )
	public static native void unlisten( int port );

	/**
	 * Asks to open a connection. The host decides the route: "localhost" or the node name of this page
	 * means a program on this page; any other node name, or a TCP host the relay allows, goes through
	 * the relay. The answer arrives through {@code netConnectResult}.
	 *
	 * @param host the host to connect to
	 * @param port the port to connect to
	 * @param id the identifier of the request
	 */
	@JSBody( params = { "host", "port", "id" }, script = "self.jolieNet.connect(host, port, id);" )
	public static native void connect( String host, int port, int id );

	/**
	 * Sends data on a connection.
	 *
	 * @param h the handle of the connection
	 * @param s the bytes to send, one character per byte
	 */
	@JSBody( params = { "h", "s" }, script = "self.jolieNet.send(h, s);" )
	public static native void send( int h, String s );

	/**
	 * Closes a connection. The peer is notified through its own {@code netClosed}.
	 *
	 * @param h the handle of the connection
	 */
	@JSBody( params = "h", script = "self.jolieNet.close(h);" )
	public static native void close( int h );
}
