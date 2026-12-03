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

/**
 * The system properties of the browser build. JolieCompatPlugin redirects every call to
 * {@code System.getProperty( String )} here; the variant with a default value is not redirected.
 *
 * The properties that describe the worker's file system have the values of a Unix system, since
 * that file system ({@code HttpFileSystem}) uses "/" as separator; the working directory is the
 * file system's (see {@code HttpFileSystem.setUserDir}). Every other property is TeaVM's: the few
 * it defines, and those set with {@code System.setProperty}, which the Runtime service uses.
 *
 * @author Santino Paja
 */
public final class SystemCompat {
	private SystemCompat() {}

	/**
	 * Replaces {@code System.getProperty( String )}.
	 *
	 * @param key the name of the property
	 * @return the value of the property, or {@code null} if it is not defined (also for a {@code null}
	 *         key, where the JDK throws)
	 */
	public static String getProperty( String key ) {
		if( key == null ) {
			return null;
		}
		switch( key ) {
		case "user.dir":
			return new java.io.File( "" ).getAbsolutePath();
		case "file.separator":
			return "/";
		case "path.separator":
			return ":";
		case "line.separator":
			return "\n";
		default:
			// Not redirected: JolieCompatPlugin excludes this class from the rule
			return System.getProperty( key );
		}
	}
}
