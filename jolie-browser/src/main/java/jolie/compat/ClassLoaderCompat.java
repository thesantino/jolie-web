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

import java.net.URL;

/**
 * Replacements for the class loader methods that Jolie calls, mostly in {@code JolieClassLoader}.
 * JolieCompatPlugin redirects each call here, with the class loader as the first argument.
 *
 * Compiled JavaScript cannot load classes at run time: every class is compiled ahead of time, and
 * there are no jar files to search. So these methods report that nothing was found. What Jolie uses
 * class loading for is provided in other ways: Java services are created from the registry in
 * {@link JavaServices}, protocols from {@link Protocols}, embedding from {@link Embedding}, and
 * resources from {@link Resources}, through their own rewrites.
 *
 * @author Santino Paja
 */
public final class ClassLoaderCompat {
	private ClassLoaderCompat() {}

	/**
	 * Replaces {@code ClassLoader.findLoadedClass}.
	 *
	 * @param l the class loader of the replaced call
	 * @param name the name of the class
	 * @return always {@code null}: no class is loaded at run time
	 */
	public static Class< ? > findLoadedClass( ClassLoader l, String name ) {
		return null;
	}

	/**
	 * Replaces {@code ClassLoader.getParent}.
	 *
	 * @param l the class loader of the replaced call
	 * @return always {@code null}, as for a class loader whose parent is the bootstrap class loader
	 */
	public static ClassLoader getParent( ClassLoader l ) {
		return null;
	}

	/**
	 * Replaces {@code URLClassLoader.findResource}. Resources are looked up by {@link Resources}
	 * instead.
	 *
	 * @param l the class loader of the replaced call
	 * @param name the name of the resource
	 * @return always {@code null}
	 */
	public static URL findResource( ClassLoader l, String name ) {
		return null;
	}

	/**
	 * Replaces {@code URLClassLoader.addURL}, which Jolie calls to add libraries (the -l option and the
	 * lib folders). There are no jar files to add in the browser, so the call does nothing.
	 *
	 * @param l the class loader of the replaced call
	 * @param u the URL to add
	 */
	public static void addURL( ClassLoader l, URL u ) {}

	/**
	 * Replaces {@code ClassLoader.loadClass}.
	 *
	 * @param l the class loader of the replaced call
	 * @param name the name of the class
	 * @return never returns normally
	 * @throws ClassNotFoundException always: no class can be loaded by name at run time
	 */
	public static Class< ? > loadClass( ClassLoader l, String name )
		throws ClassNotFoundException {
		throw new ClassNotFoundException( name );
	}
}
