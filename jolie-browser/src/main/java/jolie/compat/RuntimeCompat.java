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

import jolie.Interpreter;

/**
 * Replacements for the {@code Runtime} methods that have no meaning in a browser worker.
 * JolieCompatPlugin redirects every call here, with the runtime as the first argument.
 *
 * @author Santino Paja
 */
public final class RuntimeCompat {
	private RuntimeCompat() {}

	/**
	 * Replaces {@code Runtime.availableProcessors()}. A worker runs on one JavaScript thread, and there
	 * is nothing to size by the number of processors.
	 *
	 * @param r the runtime of the replaced call
	 * @return always 0 (the JDK guarantees at least 1)
	 */
	public static int availableProcessors( Runtime r ) {
		return 0;
	}

	/**
	 * Replaces {@code Runtime.halt( int )}. A worker cannot halt its own process, so the interpreter of
	 * the calling thread is asked to exit, in the background, as {@code JolieJS.stopProgram} does.
	 * Unlike the JDK method, this returns to the caller, and the exit status is ignored. If the calling
	 * thread belongs to no interpreter, nothing happens.
	 *
	 * @param r the runtime of the replaced call
	 * @param status the exit status, ignored
	 */
	public static void halt( Runtime r, int status ) {
		final Interpreter i = Interpreter.getInstance();
		if( i != null ) {
			new Thread( () -> i.exit( 1000 ) ).start();
		}
	}
}
