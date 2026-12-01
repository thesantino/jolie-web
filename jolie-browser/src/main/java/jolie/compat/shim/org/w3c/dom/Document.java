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

package jolie.compat.shim.org.w3c.dom;

/**
 * Browser stub of {@code org.w3c.dom.Document}, generated from the JDK's signatures: see
 * {@code jolie.compat.shim}.
 *
 * No class implements it in the browser build.
 *
 * @author Santino Paja
 */
public interface Document extends Node {
	DocumentType getDoctype();

	DOMImplementation getImplementation();

	Element getDocumentElement();

	Element createElement( java.lang.String a0 ) throws DOMException;

	DocumentFragment createDocumentFragment();

	Text createTextNode( java.lang.String a0 );

	Comment createComment( java.lang.String a0 );

	CDATASection createCDATASection( java.lang.String a0 ) throws DOMException;

	ProcessingInstruction createProcessingInstruction( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	Attr createAttribute( java.lang.String a0 ) throws DOMException;

	EntityReference createEntityReference( java.lang.String a0 ) throws DOMException;

	NodeList getElementsByTagName( java.lang.String a0 );

	Node importNode( Node a0, boolean a1 ) throws DOMException;

	Element createElementNS( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	Attr createAttributeNS( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	NodeList getElementsByTagNameNS( java.lang.String a0, java.lang.String a1 );

	Element getElementById( java.lang.String a0 );

	java.lang.String getInputEncoding();

	java.lang.String getXmlEncoding();

	boolean getXmlStandalone();

	void setXmlStandalone( boolean a0 ) throws DOMException;

	java.lang.String getXmlVersion();

	void setXmlVersion( java.lang.String a0 ) throws DOMException;

	boolean getStrictErrorChecking();

	void setStrictErrorChecking( boolean a0 );

	java.lang.String getDocumentURI();

	void setDocumentURI( java.lang.String a0 );

	Node adoptNode( Node a0 ) throws DOMException;

	DOMConfiguration getDomConfig();

	void normalizeDocument();

	Node renameNode( Node a0, java.lang.String a1, java.lang.String a2 ) throws DOMException;
}
