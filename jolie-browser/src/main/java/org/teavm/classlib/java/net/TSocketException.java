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

import java.io.IOException;

/**
 * {@code java.net.SocketException}, which TeaVM's class library lacks. It completes the hierarchy
 * of {@link TConnectException}.
 *
 * @author Santino Paja
 */
public class TSocketException extends IOException {
	private static final long serialVersionUID = -5935874303556886934L;

	/**
	 * Constructor.
	 */
	public TSocketException() {
		super();
	}

	/**
	 * Constructor.
	 *
	 * @param message the detail message
	 */
	public TSocketException( String message ) {
		super( message );
	}
}
