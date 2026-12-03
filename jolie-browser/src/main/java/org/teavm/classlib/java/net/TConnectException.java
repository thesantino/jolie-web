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

/**
 * {@code java.net.ConnectException}, which TeaVM's class library lacks: a connection was refused,
 * because nothing listens on the remote port. The virtual network throws it, as the JDK's sockets
 * do, so that a program sees the same exception (and the same name in an unhandled fault) as on the
 * JVM.
 *
 * @author Santino Paja
 */
public class TConnectException extends TSocketException {
	private static final long serialVersionUID = 3831404271622369215L;

	/**
	 * Constructor.
	 */
	public TConnectException() {
		super();
	}

	/**
	 * Constructor.
	 *
	 * @param message the detail message
	 */
	public TConnectException( String message ) {
		super( message );
	}
}
