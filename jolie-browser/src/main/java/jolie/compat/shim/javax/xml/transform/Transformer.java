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

package jolie.compat.shim.javax.xml.transform;

import java.util.HashMap;
import java.util.Map;
import jolie.compat.XmlUnsupported;

/**
 * Browser stub of {@code javax.xml.transform.Transformer}: see {@code jolie.compat.shim}.
 *
 * @author Santino Paja
 */
public class Transformer {
	private final Map< String, String > outputProperties = new HashMap<>();

	protected Transformer() {}

	public void setOutputProperty( String name, String value ) {
		outputProperties.put( name, value );
	}

	public String getOutputProperty( String name ) {
		return outputProperties.get( name );
	}

	public void reset() {
		outputProperties.clear();
	}

	public void transform( Source source, Result result ) throws TransformerException {
		throw XmlUnsupported.error( "Transformer.transform" );
	}
}
