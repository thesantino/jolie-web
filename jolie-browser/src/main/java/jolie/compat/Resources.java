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

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Map;

/**
 * Class loader resources in the browser. JolieCompatPlugin redirects the resource lookups of
 * {@code ClassLoader} here, everywhere except in this class, so that the fallback below still
 * reaches TeaVM's own implementation.
 *
 * A resource is looked up in this order:
 * <ol>
 * <li>the two resources the interpreter reads at startup, which are kept here because they are
 * generated at build time on the JVM;</li>
 * <li>the resources embedded in the compiled JavaScript by {@link JolieResourceSupplier}.</li>
 * </ol>
 * Resources have no URLs in the browser, so the lookups that return URLs find nothing.
 *
 * @author Santino Paja
 */
public final class Resources {
	/*
	 * Resource contents by name. The version must match the Jolie version the build is compiled from.
	 */
	private static final Map< String, String > FILES = Map.of(
		"libjolie.properties", "jolie.version=1.13.5-git\n",
		"ascii-logo.txt", "Jolie" );

	private Resources() {}

	/**
	 * Replaces {@code ClassLoader.getResource( String )}.
	 *
	 * @param loader the class loader of the replaced call
	 * @param name the name of the resource
	 * @return always {@code null}: resources have no URLs in the browser
	 */
	public static URL getResource( ClassLoader loader, String name ) {
		return null;
	}

	/**
	 * Replaces {@code ClassLoader.getResourceAsStream( String )}.
	 *
	 * @param loader the class loader of the replaced call
	 * @param name the name of the resource
	 * @return a stream that reads the resource, or {@code null} if it does not exist
	 */
	public static InputStream getResourceAsStream( ClassLoader loader, String name ) {
		String content = FILES.get( name );
		if( content != null ) {
			return new ByteArrayInputStream( content.getBytes( StandardCharsets.UTF_8 ) );
		}
		return ClassLoader.getSystemClassLoader().getResourceAsStream( name );
	}

	/**
	 * Replaces {@code ClassLoader.getResources( String )}, which code uses to enumerate resources, e.g.
	 * to discover extensions. None are found.
	 *
	 * @param loader the class loader of the replaced call
	 * @param name the name of the resources
	 * @return an empty enumeration
	 */
	public static Enumeration< URL > getResources( ClassLoader loader, String name ) {
		return Collections.emptyEnumeration();
	}

	/**
	 * Replaces {@code ClassLoader.getSystemResources( String )}. None are found.
	 *
	 * @param name the name of the resources
	 * @return an empty enumeration
	 */
	public static Enumeration< URL > getSystemResources( String name ) {
		return Collections.emptyEnumeration();
	}
}
