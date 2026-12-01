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

package jolie.compat.shim.org.xml.sax.helpers;

import jolie.compat.shim.org.xml.sax.*;

/**
 * Browser stub of {@code org.xml.sax.helpers.XMLFilterImpl}, generated from the JDK's signatures:
 * see {@code jolie.compat.shim}.
 *
 * Every method throws: XML is not supported in the browser build.
 *
 * @author Santino Paja
 */
public class XMLFilterImpl implements XMLFilter, EntityResolver, DTDHandler, ContentHandler, ErrorHandler {
	public XMLFilterImpl() {}

	public XMLFilterImpl( XMLReader a0 ) {}

	public void setParent( XMLReader a0 ) {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.setParent" );
	}

	public XMLReader getParent() {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.getParent" );
	}

	public void setFeature( java.lang.String a0, boolean a1 )
		throws SAXNotRecognizedException, SAXNotSupportedException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.setFeature" );
	}

	public boolean getFeature( java.lang.String a0 ) throws SAXNotRecognizedException, SAXNotSupportedException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.getFeature" );
	}

	public void setProperty( java.lang.String a0, java.lang.Object a1 )
		throws SAXNotRecognizedException, SAXNotSupportedException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.setProperty" );
	}

	public java.lang.Object getProperty( java.lang.String a0 )
		throws SAXNotRecognizedException, SAXNotSupportedException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.getProperty" );
	}

	public void setEntityResolver( EntityResolver a0 ) {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.setEntityResolver" );
	}

	public EntityResolver getEntityResolver() {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.getEntityResolver" );
	}

	public void setDTDHandler( DTDHandler a0 ) {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.setDTDHandler" );
	}

	public DTDHandler getDTDHandler() {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.getDTDHandler" );
	}

	public void setContentHandler( ContentHandler a0 ) {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.setContentHandler" );
	}

	public ContentHandler getContentHandler() {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.getContentHandler" );
	}

	public void setErrorHandler( ErrorHandler a0 ) {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.setErrorHandler" );
	}

	public ErrorHandler getErrorHandler() {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.getErrorHandler" );
	}

	public void parse( InputSource a0 ) throws SAXException, java.io.IOException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.parse" );
	}

	public void parse( java.lang.String a0 ) throws SAXException, java.io.IOException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.parse" );
	}

	public InputSource resolveEntity( java.lang.String a0, java.lang.String a1 )
		throws SAXException, java.io.IOException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.resolveEntity" );
	}

	public void notationDecl( java.lang.String a0, java.lang.String a1, java.lang.String a2 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.notationDecl" );
	}

	public void unparsedEntityDecl( java.lang.String a0, java.lang.String a1, java.lang.String a2, java.lang.String a3 )
		throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.unparsedEntityDecl" );
	}

	public void setDocumentLocator( Locator a0 ) {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.setDocumentLocator" );
	}

	public void startDocument() throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.startDocument" );
	}

	public void endDocument() throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.endDocument" );
	}

	public void startPrefixMapping( java.lang.String a0, java.lang.String a1 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.startPrefixMapping" );
	}

	public void endPrefixMapping( java.lang.String a0 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.endPrefixMapping" );
	}

	public void startElement( java.lang.String a0, java.lang.String a1, java.lang.String a2, Attributes a3 )
		throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.startElement" );
	}

	public void endElement( java.lang.String a0, java.lang.String a1, java.lang.String a2 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.endElement" );
	}

	public void characters( char[] a0, int a1, int a2 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.characters" );
	}

	public void ignorableWhitespace( char[] a0, int a1, int a2 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.ignorableWhitespace" );
	}

	public void processingInstruction( java.lang.String a0, java.lang.String a1 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.processingInstruction" );
	}

	public void skippedEntity( java.lang.String a0 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.skippedEntity" );
	}

	public void warning( SAXParseException a0 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.warning" );
	}

	public void error( SAXParseException a0 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.error" );
	}

	public void fatalError( SAXParseException a0 ) throws SAXException {
		throw jolie.compat.XmlUnsupported.error( "XMLFilterImpl.fatalError" );
	}
}
