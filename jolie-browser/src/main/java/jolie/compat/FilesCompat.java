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
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.OpenOption;
import java.nio.file.Path;

/**
 * The replacement of {@code Files.newInputStream}, to which JolieCompatPlugin redirects every call.
 * Jolie opens source files (programs, modules, include files) this way. In the browser they all
 * come from the worker's file system ({@code HttpFileSystem}): the files in memory (the program,
 * the stored files, the files written by programs), then the files on the web server (the include
 * files and packages of the standard library, served next to the page).
 *
 * @author Santino Paja
 */
public final class FilesCompat {
	private FilesCompat() {}

	/**
	 * Replaces {@code Files.newInputStream}. The options are ignored: a stream for reading is always
	 * opened.
	 *
	 * @param path the file to open
	 * @param options the open options of the replaced call
	 * @return a stream that reads the file
	 * @throws NoSuchFileException if the file does not exist
	 * @throws IOException if the file cannot be opened
	 */
	public static InputStream newInputStream( Path path, OpenOption[] options )
		throws IOException {
		String name = PathsCompat.strip( path.toString() );
		try {
			return new FileInputStream( "/" + name );
		} catch( FileNotFoundException e ) {
			throw new NoSuchFileException( name );
		}
	}
}
