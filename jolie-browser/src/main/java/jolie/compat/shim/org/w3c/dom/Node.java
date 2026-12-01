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
 * Browser stub of {@code org.w3c.dom.Node}, generated from the JDK's signatures: see
 * {@code jolie.compat.shim}.
 *
 * No class implements it in the browser build.
 *
 * @author Santino Paja
 */
public interface Node {
	public static final short ELEMENT_NODE = 1;
	public static final short ATTRIBUTE_NODE = 2;
	public static final short TEXT_NODE = 3;
	public static final short CDATA_SECTION_NODE = 4;
	public static final short ENTITY_REFERENCE_NODE = 5;
	public static final short ENTITY_NODE = 6;
	public static final short PROCESSING_INSTRUCTION_NODE = 7;
	public static final short COMMENT_NODE = 8;
	public static final short DOCUMENT_NODE = 9;
	public static final short DOCUMENT_TYPE_NODE = 10;
	public static final short DOCUMENT_FRAGMENT_NODE = 11;
	public static final short NOTATION_NODE = 12;
	public static final short DOCUMENT_POSITION_DISCONNECTED = 1;
	public static final short DOCUMENT_POSITION_PRECEDING = 2;
	public static final short DOCUMENT_POSITION_FOLLOWING = 4;
	public static final short DOCUMENT_POSITION_CONTAINS = 8;
	public static final short DOCUMENT_POSITION_CONTAINED_BY = 16;
	public static final short DOCUMENT_POSITION_IMPLEMENTATION_SPECIFIC = 32;

	java.lang.String getNodeName();

	java.lang.String getNodeValue() throws DOMException;

	void setNodeValue( java.lang.String a0 ) throws DOMException;

	short getNodeType();

	Node getParentNode();

	NodeList getChildNodes();

	Node getFirstChild();

	Node getLastChild();

	Node getPreviousSibling();

	Node getNextSibling();

	NamedNodeMap getAttributes();

	Document getOwnerDocument();

	Node insertBefore( Node a0, Node a1 ) throws DOMException;

	Node replaceChild( Node a0, Node a1 ) throws DOMException;

	Node removeChild( Node a0 ) throws DOMException;

	Node appendChild( Node a0 ) throws DOMException;

	boolean hasChildNodes();

	Node cloneNode( boolean a0 );

	void normalize();

	boolean isSupported( java.lang.String a0, java.lang.String a1 );

	java.lang.String getNamespaceURI();

	java.lang.String getPrefix();

	void setPrefix( java.lang.String a0 ) throws DOMException;

	java.lang.String getLocalName();

	boolean hasAttributes();

	java.lang.String getBaseURI();

	short compareDocumentPosition( Node a0 ) throws DOMException;

	java.lang.String getTextContent() throws DOMException;

	void setTextContent( java.lang.String a0 ) throws DOMException;

	boolean isSameNode( Node a0 );

	java.lang.String lookupPrefix( java.lang.String a0 );

	boolean isDefaultNamespace( java.lang.String a0 );

	java.lang.String lookupNamespaceURI( java.lang.String a0 );

	boolean isEqualNode( Node a0 );

	java.lang.Object getFeature( java.lang.String a0, java.lang.String a1 );

	java.lang.Object setUserData( java.lang.String a0, java.lang.Object a1, UserDataHandler a2 );

	java.lang.Object getUserData( java.lang.String a0 );
}
