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

import org.teavm.jso.JSBody;

/**
 * The calls from Java to the page, through the functions worker.js defines on {@code self}: text
 * output and the end of a program. worker.js forwards both to the page as messages ("out" and
 * "exited").
 *
 * If worker.js has not defined a function (e.g., when the module is loaded by another host), the
 * call does nothing.
 *
 * @author Santino Paja
 */
public final class Output {
	private Output() {}

	/**
	 * Writes text to the page output. Standard output and standard error arrive here through
	 * {@code PageOutputStream}.
	 *
	 * @param s the text to write
	 */
	@JSBody( params = "s", script = "if (self.jolieOut) self.jolieOut(s);" )
	public static native void write( String s );

	/**
	 * Tells the page that a program has ended. worker.js sends the message only after the pending
	 * writes to the persistent storage are done, so that the page sees the program's files.
	 *
	 * @param name the name of the program
	 */
	@JSBody( params = "name", script = "if (self.jolieExited) self.jolieExited(name);" )
	public static native void exited( String name );
}
