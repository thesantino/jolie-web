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

/**
 * Replacements for the {@code Thread} methods that TeaVM's class library lacks. JolieCompatPlugin
 * redirects every call here, on {@code Thread} and its subclasses alike.
 *
 * @author Santino Paja
 */
public final class ThreadCompat {
	private ThreadCompat() {}

	/**
	 * Replaces {@code Thread.setContextClassLoader}. The interpreter sets the class loader of every
	 * thread it starts, so that code running in it loads classes through the program's
	 * {@code JolieClassLoader}. No class is loaded at run time in the browser (see
	 * {@link ClassLoaderCompat}), so the call does nothing.
	 *
	 * @param t the thread of the replaced call
	 * @param l the class loader to set
	 */
	public static void setContextClassLoader( Thread t, ClassLoader l ) {}
}
