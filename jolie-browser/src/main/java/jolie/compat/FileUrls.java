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

package jolie.compat;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.net.URLStreamHandlerFactory;

/**
 * Support for "file:" URLs, which TeaVM's {@code URL} lacks: it opens only http and https URLs, and
 * fails with "Unsupported protocol" for any other. A file URL is read here from the worker's file
 * system, as a FileInputStream would read it; a relative one ("file:dir/f.ini") is relative to the
 * working directory, as on the JVM. Used, e.g., by the auto medium, which reads locations from
 * files. JolieJS installs the factory once, when the worker starts.
 *
 * @author Santino Paja
 */
public final class FileUrls implements URLStreamHandlerFactory {
	@Override
	public URLStreamHandler createURLStreamHandler( String protocol ) {
		return "file".equals( protocol ) ? new Handler() : null;
	}

	private static final class Handler extends URLStreamHandler {
		@Override
		protected URLConnection openConnection( URL u ) {
			return new Connection( u );
		}
	}

	private static final class Connection extends URLConnection {
		Connection( URL url ) {
			super( url );
		}

		@Override
		public void connect() {
			connected = true;
		}

		@Override
		public InputStream getInputStream()
			throws IOException {
			connect();
			return new FileInputStream( url.getPath() );
		}
	}
}
