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
import jolie.compat.shim.org.xml.sax.XMLReader;

/**
 * Browser stub of {@code javax.xml.parsers.SAXParser}: see {@code jolie.compat.shim}.
 *
 * Never instantiated in the browser build (SAXParserFactory.newSAXParser throws).
 *
 * @author Santino Paja
 */
public abstract class SAXParser {
	protected SAXParser() {}

	public XMLReader getXMLReader() throws SAXException {
		throw XmlUnsupported.error( "SAXParser.getXMLReader" );
	}

	public boolean isNamespaceAware() {
		return false;
	}

	public boolean isValidating() {
		return false;
	}

	public void setProperty( String name, Object value ) {}

	public Object getProperty( String name ) {
		return null;
	}
}
