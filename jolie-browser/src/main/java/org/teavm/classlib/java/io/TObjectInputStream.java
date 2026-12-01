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

package org.teavm.classlib.java.io;

import java.io.IOException;
import java.io.InputStream;

/**
 * {@code java.io.ObjectInputStream}, which TeaVM's class library lacks, reduced to what makes Jolie
 * compile. The interpreter reads compiled programs (serialised parse trees) with it; the browser
 * build only runs source programs, so {@link #readObject()} always fails, and the constructor does
 * not read a stream header as the JDK's does.
 *
 * @author Santino Paja
 */
public class TObjectInputStream extends InputStream {
	private final InputStream in;

	/**
	 * Constructor.
	 *
	 * @param in the stream to read from
	 * @throws IOException declared for compatibility with the JDK constructor; never thrown
	 */
	public TObjectInputStream( InputStream in )
		throws IOException {
		this.in = in;
	}

	/**
	 * Not supported: Java deserialisation is not available in the browser.
	 *
	 * @return never returns normally
	 * @throws IOException always
	 * @throws ClassNotFoundException never; declared for compatibility with the JDK method
	 */
	public Object readObject()
		throws IOException, ClassNotFoundException {
		throw new IOException( "serialized programs are not supported in the browser" );
	}

	@Override
	public int read()
		throws IOException {
		return in.read();
	}

	/**
	 * Closes the underlying stream, as the JDK class does.
	 *
	 * @throws IOException if the underlying stream fails to close
	 */
	@Override
	public void close()
		throws IOException {
		in.close();
	}
}
