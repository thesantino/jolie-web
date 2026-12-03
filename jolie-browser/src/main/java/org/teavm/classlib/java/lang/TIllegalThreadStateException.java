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

package org.teavm.classlib.java.lang;

/**
 * {@code java.lang.IllegalThreadStateException}, which TeaVM's class library lacks. It is thrown by
 * {@link TProcess#exitValue()} for a process that has not ended yet.
 *
 * @author Santino Paja
 */
public class TIllegalThreadStateException extends IllegalArgumentException {
	private static final long serialVersionUID = -7626246362397460174L;

	/**
	 * Constructor.
	 */
	public TIllegalThreadStateException() {
		super();
	}

	/**
	 * Constructor.
	 *
	 * @param message the detail message
	 */
	public TIllegalThreadStateException( String message ) {
		super( message );
	}
}
