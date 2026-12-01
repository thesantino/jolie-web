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

import java.io.InputStream;
import java.io.Reader;

/**
 * Browser stub of {@code org.xml.sax.InputSource}: see {@code jolie.compat.shim}.
 *
 * @author Santino Paja
 */
public class InputSource {
	private InputStream byteStream;
	private Reader characterStream;
	private String systemId;
	private String encoding;
	private String publicId;

	public InputSource() {}

	public InputSource( String systemId ) {
		this.systemId = systemId;
	}

	public InputSource( InputStream byteStream ) {
		this.byteStream = byteStream;
	}

	public InputSource( Reader characterStream ) {
		this.characterStream = characterStream;
	}

	public InputStream getByteStream() {
		return byteStream;
	}

	public void setByteStream( InputStream byteStream ) {
		this.byteStream = byteStream;
	}

	public Reader getCharacterStream() {
		return characterStream;
	}

	public void setCharacterStream( Reader characterStream ) {
		this.characterStream = characterStream;
	}

	public String getEncoding() {
		return encoding;
	}

	public void setEncoding( String encoding ) {
		this.encoding = encoding;
	}

	public String getSystemId() {
		return systemId;
	}

	public void setSystemId( String systemId ) {
		this.systemId = systemId;
	}

	public String getPublicId() {
		return publicId;
	}

	public void setPublicId( String publicId ) {
		this.publicId = publicId;
	}

	public boolean isEmpty() {
		return characterStream == null && byteStream == null && systemId == null;
	}
}
