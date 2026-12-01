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
 * Browser stub of {@code org.xml.sax.SAXParseException}: see {@code jolie.compat.shim}.
 *
 * @author Santino Paja
 */
public class SAXParseException extends SAXException {
	private final String publicId;
	private final String systemId;
	private final int lineNumber;
	private final int columnNumber;

	public SAXParseException( String message, Locator locator ) {
		this( message, locator, null );
	}

	public SAXParseException( String message, Locator locator, Exception e ) {
		super( message, e );
		this.publicId = locator == null ? null : locator.getPublicId();
		this.systemId = locator == null ? null : locator.getSystemId();
		this.lineNumber = locator == null ? -1 : locator.getLineNumber();
		this.columnNumber = locator == null ? -1 : locator.getColumnNumber();
	}

	public SAXParseException( String message, String publicId, String systemId, int lineNumber, int columnNumber ) {
		this( message, publicId, systemId, lineNumber, columnNumber, null );
	}

	public SAXParseException( String message, String publicId, String systemId, int lineNumber, int columnNumber,
		Exception e ) {
		super( message, e );
		this.publicId = publicId;
		this.systemId = systemId;
		this.lineNumber = lineNumber;
		this.columnNumber = columnNumber;
	}

	public String getPublicId() {
		return publicId;
	}

	public String getSystemId() {
		return systemId;
	}

	public int getLineNumber() {
		return lineNumber;
	}

	public int getColumnNumber() {
		return columnNumber;
	}
}
