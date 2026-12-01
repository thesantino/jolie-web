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
import jolie.net.ext.CommProtocolFactory;

/**
 * The registry of the communication protocols available in the browser build.
 *
 * On the JVM, {@code JolieClassLoader.createCommProtocolFactory} finds a protocol by loading the
 * extension that declares it. Compiled JavaScript cannot load classes by name, so each available
 * protocol is registered here (see {@code JolieJS.init}) with a function that creates its factory.
 * JolieCompatPlugin redirects {@code createCommProtocolFactory} to {@link #create}.
 *
 * @author Santino Paja
 */
public final class Protocols {
	/* Factory constructors of the registered protocols, by protocol name. */
	private static final Map< String, Function< CommCore, CommProtocolFactory > > MAP = new HashMap<>();

	private Protocols() {}

	/**
	 * Registers a protocol.
	 *
	 * @param name the name of the protocol, as written in ports (e.g., "sodep")
	 * @param f creates the protocol factory for a CommCore
	 */
	public static void register( String name, Function< CommCore, CommProtocolFactory > f ) {
		MAP.put( name, f );
	}

	/**
	 * Replaces {@code JolieClassLoader.createCommProtocolFactory}.
	 *
	 * @param loader the class loader of the replaced call, not needed here
	 * @param name the name of the protocol
	 * @param core the CommCore that will use the factory
	 * @return a new factory for the protocol, or {@code null} if it is not available, as the original
	 *         returns for an unknown protocol
	 */
	public static CommProtocolFactory create( Object loader, String name, CommCore core ) {
		Function< CommCore, CommProtocolFactory > f = MAP.get( name );
		return f == null ? null : f.apply( core );
	}
}
