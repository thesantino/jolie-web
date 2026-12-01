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
 * Browser stub of {@code org.xml.sax.XMLReader}, generated from the JDK's signatures: see
 * {@code jolie.compat.shim}.
 *
 * No class implements it in the browser build.
 *
 * @author Santino Paja
 */
public interface XMLReader {
	boolean getFeature( java.lang.String a0 ) throws SAXNotRecognizedException, SAXNotSupportedException;

	void setFeature( java.lang.String a0, boolean a1 ) throws SAXNotRecognizedException, SAXNotSupportedException;

	java.lang.Object getProperty( java.lang.String a0 ) throws SAXNotRecognizedException, SAXNotSupportedException;

	void setProperty( java.lang.String a0, java.lang.Object a1 )
		throws SAXNotRecognizedException, SAXNotSupportedException;

	void setEntityResolver( EntityResolver a0 );

	EntityResolver getEntityResolver();

	void setDTDHandler( DTDHandler a0 );

	DTDHandler getDTDHandler();

	void setContentHandler( ContentHandler a0 );

	ContentHandler getContentHandler();

	void setErrorHandler( ErrorHandler a0 );

	ErrorHandler getErrorHandler();

	void parse( InputSource a0 ) throws java.io.IOException, SAXException;

	void parse( java.lang.String a0 ) throws java.io.IOException, SAXException;
}
