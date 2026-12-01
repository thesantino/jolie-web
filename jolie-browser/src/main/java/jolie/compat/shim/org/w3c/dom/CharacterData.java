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
 * Browser stub of {@code org.w3c.dom.CharacterData}, generated from the JDK's signatures: see
 * {@code jolie.compat.shim}.
 *
 * No class implements it in the browser build.
 *
 * @author Santino Paja
 */
public interface CharacterData extends Node {
	java.lang.String getData() throws DOMException;

	void setData( java.lang.String a0 ) throws DOMException;

	int getLength();

	java.lang.String substringData( int a0, int a1 ) throws DOMException;

	void appendData( java.lang.String a0 ) throws DOMException;

	void insertData( int a0, java.lang.String a1 ) throws DOMException;

	void deleteData( int a0, int a1 ) throws DOMException;

	void replaceData( int a0, int a1, java.lang.String a2 ) throws DOMException;
}
