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
 * Browser stub of {@code org.xml.sax.Attributes}, generated from the JDK's signatures: see
 * {@code jolie.compat.shim}.
 *
 * No class implements it in the browser build.
 *
 * @author Santino Paja
 */
public interface Attributes {
	int getLength();

	java.lang.String getURI( int a0 );

	java.lang.String getLocalName( int a0 );

	java.lang.String getQName( int a0 );

	java.lang.String getType( int a0 );

	java.lang.String getValue( int a0 );

	int getIndex( java.lang.String a0, java.lang.String a1 );

	int getIndex( java.lang.String a0 );

	java.lang.String getType( java.lang.String a0, java.lang.String a1 );

	java.lang.String getType( java.lang.String a0 );

	java.lang.String getValue( java.lang.String a0, java.lang.String a1 );

	java.lang.String getValue( java.lang.String a0 );
}
