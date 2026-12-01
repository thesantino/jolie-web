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

package org.teavm.classlib.java.io;

/**
 * {@code java.io.IOError}, which TeaVM's class library lacks: thrown when a serious I/O error
 * occurs, e.g. by {@code Console.readLine}, and by its browser replacement in
 * {@code jolie.compat.io.Stdin}.
 *
 * @author Santino Paja
 */
public class TIOError extends Error {
	private static final long serialVersionUID = 67100927991680413L;

	/**
	 * Constructor.
	 *
	 * @param cause the cause of this error
	 */
	public TIOError( Throwable cause ) {
		super( cause );
	}
}
