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

package jolie.compat.shim.org.xml.sax;

/**
 * Browser stub of {@code org.xml.sax.SAXException}: see {@code jolie.compat.shim}.
 *
 * @author Santino Paja
 */
public class SAXException extends Exception {
	private final Exception exception;

	public SAXException() {
		super();
		this.exception = null;
	}

	public SAXException( String message ) {
		super( message );
		this.exception = null;
	}

	public SAXException( Exception e ) {
		super( e );
		this.exception = e;
	}

	public SAXException( String message, Exception e ) {
		super( message, e );
		this.exception = e;
	}

	public Exception getException() {
		return exception;
	}
}
