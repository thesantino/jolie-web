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

/**
 * Browser stub of {@code javax.xml.parsers.DocumentBuilderFactory}: see {@code jolie.compat.shim}.
 *
 * Every setting is accepted and stored; building documents throws (see DocumentBuilder).
 *
 * @author Santino Paja
 */
public class DocumentBuilderFactory {
	private boolean namespaceAware;
	private boolean validating;
	private boolean ignoringElementContentWhitespace;
	private boolean expandEntityReferences = true;
	private boolean ignoringComments;
	private boolean coalescing;
	private boolean xIncludeAware;

	protected DocumentBuilderFactory() {}

	public static DocumentBuilderFactory newInstance() {
		return new DocumentBuilderFactory();
	}

	public static DocumentBuilderFactory newDefaultInstance() {
		return new DocumentBuilderFactory();
	}

	public static DocumentBuilderFactory newNSInstance() {
		DocumentBuilderFactory f = new DocumentBuilderFactory();
		f.setNamespaceAware( true );
		return f;
	}

	public DocumentBuilder newDocumentBuilder() throws ParserConfigurationException {
		return new DocumentBuilder();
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

	public void setIgnoringElementContentWhitespace( boolean whitespace ) {
		ignoringElementContentWhitespace = whitespace;
	}

	public boolean isIgnoringElementContentWhitespace() {
		return ignoringElementContentWhitespace;
	}

	public void setExpandEntityReferences( boolean expandEntityRef ) {
		expandEntityReferences = expandEntityRef;
	}

	public boolean isExpandEntityReferences() {
		return expandEntityReferences;
	}

	public void setIgnoringComments( boolean ignoreComments ) {
		ignoringComments = ignoreComments;
	}

	public boolean isIgnoringComments() {
		return ignoringComments;
	}

	public void setCoalescing( boolean coalescing ) {
		this.coalescing = coalescing;
	}

	public boolean isCoalescing() {
		return coalescing;
	}

	public void setXIncludeAware( boolean state ) {
		xIncludeAware = state;
	}

	public boolean isXIncludeAware() {
		return xIncludeAware;
	}

	public void setAttribute( String name, Object value ) {}

	public Object getAttribute( String name ) {
		return null;
	}

	public void setFeature( String name, boolean value ) throws ParserConfigurationException {}

	public boolean getFeature( String name ) throws ParserConfigurationException {
		return false;
	}
}
