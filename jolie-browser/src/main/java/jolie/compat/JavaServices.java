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
import java.util.function.Supplier;
import jolie.runtime.JavaService;

/**
 * The registry of the Java services available in the browser build.
 *
 * On the JVM, a Jolie program embeds a Java service by class name, and the interpreter loads that
 * class and instantiates it through reflection. Compiled JavaScript cannot load a class by name,
 * and TeaVM only compiles the classes the program refers to. So each available service is
 * registered here (see {@code JolieJS.init}) with its class name and a constructor reference, which
 * also makes TeaVM compile it. JolieCompatPlugin redirects
 * {@code JavaServiceNodeLoader.loadJavaClass} to {@link #create}.
 *
 * @author Santino Paja
 */
public final class JavaServices {
	/* Constructors of the registered services, by class name. Filled once, when the worker starts. */
	private static final Map< String, Supplier< JavaService > > MAP = new HashMap<>();

	private JavaServices() {}

	/**
	 * Registers a Java service.
	 *
	 * @param name the fully qualified class name of the service, as programs refer to it
	 * @param s creates a new instance of the service
	 */
	public static void register( String name, Supplier< JavaService > s ) {
		MAP.put( name, s );
	}

	/**
	 * Replaces {@code JavaServiceNodeLoader.loadJavaClass}: creates a new instance of a registered
	 * service.
	 *
	 * @param loader the loader of the replaced call, not needed here
	 * @param name the fully qualified class name of the service
	 * @return a new instance of the service
	 * @throws IllegalStateException if no service is registered under that name, e.g. a service that is
	 *         not available in the browser
	 */
	public static JavaService create( Object loader, String name ) {
		Supplier< JavaService > s = MAP.get( name );
		if( s == null ) {
			throw new IllegalStateException( "Java service not registered in the browser: " + name );
		}
		return s.get();
	}
}
