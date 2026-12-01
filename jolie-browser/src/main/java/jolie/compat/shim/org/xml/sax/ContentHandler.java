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
 * Browser stub of {@code org.xml.sax.ContentHandler}, generated from the JDK's signatures: see
 * {@code jolie.compat.shim}.
 *
 * No class implements it in the browser build.
 *
 * @author Santino Paja
 */
public interface ContentHandler {
	void setDocumentLocator( Locator a0 );

	void startDocument() throws SAXException;

	public default void declaration( java.lang.String a0, java.lang.String a1, java.lang.String a2 )
		throws SAXException {}

	void endDocument() throws SAXException;

	void startPrefixMapping( java.lang.String a0, java.lang.String a1 ) throws SAXException;

	void endPrefixMapping( java.lang.String a0 ) throws SAXException;

	void startElement( java.lang.String a0, java.lang.String a1, java.lang.String a2, Attributes a3 )
		throws SAXException;

	void endElement( java.lang.String a0, java.lang.String a1, java.lang.String a2 ) throws SAXException;

	void characters( char[] a0, int a1, int a2 ) throws SAXException;

	void ignorableWhitespace( char[] a0, int a1, int a2 ) throws SAXException;

	void processingInstruction( java.lang.String a0, java.lang.String a1 ) throws SAXException;

	void skippedEntity( java.lang.String a0 ) throws SAXException;
}
