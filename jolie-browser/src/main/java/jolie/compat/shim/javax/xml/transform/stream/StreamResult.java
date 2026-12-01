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

package jolie.compat.shim.javax.xml.transform.stream;

import java.io.OutputStream;
import java.io.Writer;
import jolie.compat.shim.javax.xml.transform.Result;

/**
 * Browser stub of {@code javax.xml.transform.stream.StreamResult}: see {@code jolie.compat.shim}.
 *
 * @author Santino Paja
 */
public class StreamResult implements Result {
	private OutputStream outputStream;
	private Writer writer;
	private String systemId;

	public StreamResult() {}

	public StreamResult( OutputStream outputStream ) {
		this.outputStream = outputStream;
	}

	public StreamResult( Writer writer ) {
		this.writer = writer;
	}

	public StreamResult( String systemId ) {
		this.systemId = systemId;
	}

	public OutputStream getOutputStream() {
		return outputStream;
	}

	public void setOutputStream( OutputStream outputStream ) {
		this.outputStream = outputStream;
	}

	public Writer getWriter() {
		return writer;
	}

	public void setWriter( Writer writer ) {
		this.writer = writer;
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
