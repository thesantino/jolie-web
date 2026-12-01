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

package jolie.compat.shim.javax.xml.transform.dom;

import jolie.compat.shim.javax.xml.transform.Source;
import jolie.compat.shim.org.w3c.dom.Node;

/**
 * Browser stub of {@code javax.xml.transform.dom.DOMSource}: see {@code jolie.compat.shim}.
 *
 * @author Santino Paja
 */
public class DOMSource implements Source {
	private Node node;
	private String systemId;

	public DOMSource() {}

	public DOMSource( Node n ) {
		node = n;
	}

	public DOMSource( Node n, String systemId ) {
		node = n;
		this.systemId = systemId;
	}

	public Node getNode() {
		return node;
	}

	public void setNode( Node node ) {
		this.node = node;
	}

	@Override
	public void setSystemId( String systemId ) {
		this.systemId = systemId;
	}

	@Override
	public String getSystemId() {
		return systemId;
	}
}
