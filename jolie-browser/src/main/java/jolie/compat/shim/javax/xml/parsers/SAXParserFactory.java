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

package jolie.compat.shim.javax.xml.parsers;

import jolie.compat.XmlUnsupported;
import jolie.compat.shim.org.xml.sax.SAXException;

/**
 * Browser stub of {@code javax.xml.parsers.SAXParserFactory}: see {@code jolie.compat.shim}.
 *
 * Configuring succeeds, creating a parser throws (XML is not supported in the browser build).
 *
 * @author Santino Paja
 */
public class SAXParserFactory {
	private boolean namespaceAware;
	private boolean validating;

	protected SAXParserFactory() {}

	public static SAXParserFactory newInstance() {
		return new SAXParserFactory();
	}

	public static SAXParserFactory newDefaultInstance() {
		return new SAXParserFactory();
	}

	public static SAXParserFactory newNSInstance() {
		SAXParserFactory f = new SAXParserFactory();
		f.setNamespaceAware( true );
		return f;
	}

	public SAXParser newSAXParser() throws ParserConfigurationException, SAXException {
		throw XmlUnsupported.error( "SAXParserFactory.newSAXParser" );
	}

	public void setNamespaceAware( boolean awareness ) {
		namespaceAware = awareness;
	}

	public boolean isNamespaceAware() {
		return namespaceAware;
	}

	public void setValidating( boolean validating ) {
		this.validating = validating;
	}

	public boolean isValidating() {
		return validating;
	}

	public void setXIncludeAware( boolean state ) {}

	public boolean isXIncludeAware() {
		return false;
	}

	public void setFeature( String name, boolean value ) {}

	public boolean getFeature( String name ) {
		return false;
	}
}
