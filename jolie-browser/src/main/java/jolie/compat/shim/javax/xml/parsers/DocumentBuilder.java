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

import java.io.IOException;
import java.io.InputStream;
import jolie.compat.XmlUnsupported;
import jolie.compat.shim.org.w3c.dom.Document;
import jolie.compat.shim.org.xml.sax.InputSource;
import jolie.compat.shim.org.xml.sax.SAXException;

/**
 * Browser stub of {@code javax.xml.parsers.DocumentBuilder}: see {@code jolie.compat.shim}.
 *
 * @author Santino Paja
 */
public class DocumentBuilder {
	protected DocumentBuilder() {}

	public Document newDocument() {
		throw XmlUnsupported.error( "DocumentBuilder.newDocument" );
	}

	public Document parse( InputSource is ) throws SAXException, IOException {
		throw XmlUnsupported.error( "DocumentBuilder.parse" );
	}

	public Document parse( InputStream is ) throws SAXException, IOException {
		throw XmlUnsupported.error( "DocumentBuilder.parse" );
	}

	public boolean isNamespaceAware() {
		return true;
	}
}
