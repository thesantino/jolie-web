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

package jolie.compat;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import jolie.net.CommCore;
import jolie.net.ext.CommChannelFactory;
import jolie.net.ext.CommListenerFactory;

/**
 * The registry of the communication media available in the browser build, besides socket.
 *
 * A medium is the scheme of a location ("local", "auto", ...). On the JVM, CommCore creates the
 * socket medium itself, and {@code JolieClassLoader} finds the others by loading the extension that
 * declares them. Compiled JavaScript cannot load classes by name, so each available medium is
 * registered here (see {@code JolieJS.init}) with functions that create its channel and listener
 * factories, and JolieCompatPlugin redirects {@code createCommChannelFactory} and
 * {@code createCommListenerFactory} here, as {@link Protocols} does for protocols. The socket
 * medium is not here: CommCore creates it, and JolieCompatPlugin replaces it with the virtual
 * network.
 *
 * @author Santino Paja
 */
public final class Media {
	private static final Map< String, Function< CommCore, CommChannelFactory > > CHANNELS = new HashMap<>();
	private static final Map< String, Function< CommCore, CommListenerFactory > > LISTENERS = new HashMap<>();

	private Media() {}

	/**
	 * Registers a medium.
	 *
	 * @param name the name of the medium, as written in locations (e.g., "local")
	 * @param channels creates the channel factory of the medium for a CommCore
	 * @param listeners creates the listener factory of the medium for a CommCore
	 */
	public static void register( String name, Function< CommCore, CommChannelFactory > channels,
		Function< CommCore, CommListenerFactory > listeners ) {
		CHANNELS.put( name, channels );
		LISTENERS.put( name, listeners );
	}

	/**
	 * Replaces {@code JolieClassLoader.createCommChannelFactory}.
	 *
	 * @param loader the class loader of the replaced call, not needed here
	 * @param name the name of the medium
	 * @param core the CommCore that will use the factory
	 * @return a new channel factory for the medium, or {@code null} if it is not available, as the
	 *         original returns for an unknown medium
	 */
	public static CommChannelFactory createChannelFactory( Object loader, String name, CommCore core ) {
		Function< CommCore, CommChannelFactory > f = CHANNELS.get( name );
		return f == null ? null : f.apply( core );
	}

	/**
	 * Replaces {@code JolieClassLoader.createCommListenerFactory}.
	 *
	 * @param loader the class loader of the replaced call, not needed here
	 * @param name the name of the medium
	 * @param core the CommCore that will use the factory
	 * @return a new listener factory for the medium, or {@code null} if it is not available
	 */
	public static CommListenerFactory createListenerFactory( Object loader, String name, CommCore core ) {
		Function< CommCore, CommListenerFactory > f = LISTENERS.get( name );
		return f == null ? null : f.apply( core );
	}
}
