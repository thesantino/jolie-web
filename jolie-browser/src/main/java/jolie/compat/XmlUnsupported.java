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
 * The error raised when code reaches actual XML processing in the browser build. The XML classes in
 * {@code jolie.compat.shim} are stubs: they can be created, so that the http protocol starts, but
 * their parsing and transforming methods throw this error. Keeping the message in one place gives
 * the same explanation, and the same advice, wherever XML is reached.
 *
 * @author Santino Paja
 */
public final class XmlUnsupported {
	private XmlUnsupported() {}

	/**
	 * Creates the error. The caller throws it, so that the compiler sees that the calling method does
	 * not return: {@code throw XmlUnsupported.error( "DocumentBuilder.parse" );}
	 *
	 * @param what the XML operation that was attempted
	 * @return the error to throw
	 */
	public static UnsupportedOperationException error( String what ) {
		return new UnsupportedOperationException(
			"XML is not supported in the browser build (" + what + "). Use format = \"json\"." );
	}
}
