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

package jolie.compat.shim.jolie.cli;

/**
 * The browser version of {@code jolie.cli.CommandLineException}, thrown by
 * {@link CommandLineParser} when a command line cannot be parsed. The command line module is not
 * part of the browser build, so BrowserSubstitutionPolicy substitutes this class for the original
 * at compile time.
 *
 * @author Santino Paja
 */
public class CommandLineException extends Exception {
	private static final long serialVersionUID = 1L;

	/**
	 * Constructor.
	 *
	 * @param message the description of the problem
	 */
	public CommandLineException( String message ) {
		super( message );
	}
}
