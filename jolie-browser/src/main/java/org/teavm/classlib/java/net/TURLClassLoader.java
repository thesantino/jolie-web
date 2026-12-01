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

package org.teavm.classlib.java.net;

import java.net.URL;

/**
 * {@code java.net.URLClassLoader}, which TeaVM's class library lacks, reduced to what makes
 * {@code JolieClassLoader} (its subclass) compile. Nothing can be loaded at run time in the
 * browser: the URLs and the parent are ignored, and the methods JolieClassLoader calls on its
 * superclass are redirected to {@code jolie.compat.ClassLoaderCompat} by JolieCompatPlugin.
 *
 * @author Santino Paja
 */
public class TURLClassLoader extends ClassLoader {
	/**
	 * Constructor.
	 *
	 * @param urls the URLs to load classes from, ignored
	 * @param parent the parent class loader, ignored
	 */
	public TURLClassLoader( URL[] urls, ClassLoader parent ) {
		super();
	}

	/**
	 * Finds no class.
	 *
	 * @param name the name of the class
	 * @return never returns normally
	 * @throws ClassNotFoundException always
	 */
	@Override
	protected Class< ? > findClass( String name )
		throws ClassNotFoundException {
		throw new ClassNotFoundException( name );
	}
}
