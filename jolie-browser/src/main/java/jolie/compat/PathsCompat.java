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

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Conversions between {@code file:} URIs and paths, replacing {@code Paths.get( URI )} and
 * {@code Path.toUri()}, which TeaVM's class library does not support. Jolie uses both when it
 * locates modules and include files. Paths are those of the worker's file system
 * ({@code HttpFileSystem}), whose working directory is "/".
 *
 * @author Santino Paja
 */
public final class PathsCompat {
	private PathsCompat() {}

	/**
	 * Replaces {@code Paths.get( URI )}. The call to {@code Paths.get( String )} below is not
	 * rewritten: JolieCompatPlugin only redirects the URI variant.
	 *
	 * @param uri the URI to convert
	 * @return the path of the URI
	 * @throws FileSystemNotFoundException if the URI is not a {@code file:} URI with a path, as on the
	 *         JVM for a scheme without a file system
	 */
	public static Path get( URI uri ) {
		if( "file".equals( uri.getScheme() ) && uri.getPath() != null ) {
			return Paths.get( uri.getPath() );
		}
		throw new FileSystemNotFoundException( String.valueOf( uri ) );
	}

	/**
	 * Removes any sequence of "file:" and "/" prefixes from a string, e.g. "file:/file:/types/X"
	 * becomes "types/X". Jolie sometimes builds such strings by converting a URI to a string and back
	 * more than once.
	 *
	 * @param s the string to clean
	 * @return the string without its leading "file:" and "/" prefixes
	 */
	public static String strip( String s ) {
		while( true ) {
			if( s.startsWith( "file:" ) ) {
				s = s.substring( 5 );
			} else if( s.startsWith( "/" ) ) {
				s = s.substring( 1 );
			} else {
				return s;
			}
		}
	}

	/**
	 * Replaces {@code Path.toUri()}. Relative paths are resolved against the working directory "/". The
	 * URI is built from its parts, so that characters such as spaces are escaped.
	 *
	 * @param p the path to convert
	 * @return the {@code file:} URI of the path, in the form {@code file:/path}
	 * @throws IllegalArgumentException if the path cannot be part of a URI
	 */
	public static URI toUri( Path p ) {
		String s = "/" + strip( p.toString() );
		try {
			return new URI( "file", null, s, null );
		} catch( URISyntaxException e ) {
			throw new IllegalArgumentException( e.getMessage(), e );
		}
	}
}
