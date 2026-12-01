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
 * Browser stub of {@code org.w3c.dom.Element}, generated from the JDK's signatures: see
 * {@code jolie.compat.shim}.
 *
 * No class implements it in the browser build.
 *
 * @author Santino Paja
 */
public interface Element extends Node {
	java.lang.String getTagName();

	java.lang.String getAttribute( java.lang.String a0 );

	void setAttribute( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	void removeAttribute( java.lang.String a0 ) throws DOMException;

	Attr getAttributeNode( java.lang.String a0 );

	Attr setAttributeNode( Attr a0 ) throws DOMException;

	Attr removeAttributeNode( Attr a0 ) throws DOMException;

	NodeList getElementsByTagName( java.lang.String a0 );

	java.lang.String getAttributeNS( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	void setAttributeNS( java.lang.String a0, java.lang.String a1, java.lang.String a2 ) throws DOMException;

	void removeAttributeNS( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	Attr getAttributeNodeNS( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	Attr setAttributeNodeNS( Attr a0 ) throws DOMException;

	NodeList getElementsByTagNameNS( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	boolean hasAttribute( java.lang.String a0 );

	boolean hasAttributeNS( java.lang.String a0, java.lang.String a1 ) throws DOMException;

	TypeInfo getSchemaTypeInfo();

	void setIdAttribute( java.lang.String a0, boolean a1 ) throws DOMException;

	void setIdAttributeNS( java.lang.String a0, java.lang.String a1, boolean a2 ) throws DOMException;

	void setIdAttributeNode( Attr a0, boolean a1 ) throws DOMException;
}
