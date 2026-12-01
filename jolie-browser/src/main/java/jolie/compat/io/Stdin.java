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

package jolie.compat.io;

import java.io.ByteArrayOutputStream;
import java.io.IOError;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import jolie.compat.net.BytePipe;

/**
 * The standard input of a worker. The page pushes text into it (worker messages "stdin" and
 * "stdinEof"), and Java code reads it with blocking calls, as it would read the standard input of a
 * process.
 *
 * There are two ways to read it, and they share the same bytes, as {@code System.in} and
 * {@code System.console()} do on the JVM: {@link #stream()}, used by the Console service's input
 * thread (registerForInput), and {@link #readLine()}, used by its readLine operation. Whoever reads
 * first gets the next bytes. {@link #readLine()} reads one byte at a time, never past the end of
 * its line, so the rest of the input stays available to the other reader.
 *
 * @author Santino Paja
 */
public final class Stdin {
	private static final BytePipe PIPE = new BytePipe();

	private Stdin() {}

	/**
	 * Appends text to the standard input. Called by JolieJS when the page sends input. Text pushed
	 * after {@link #close()} is dropped, as a closed terminal would drop it.
	 *
	 * @param text the text to append
	 */
	public static void push( String text ) {
		try {
			PIPE.out.write( text.getBytes( StandardCharsets.UTF_8 ) );
			PIPE.out.flush();
		} catch( IOException e ) {
			// The input is already closed
		}
	}

	/**
	 * Closes the standard input: readers get the data still buffered, then end of input. Called by
	 * JolieJS when the page ends the input.
	 */
	public static void close() {
		PIPE.close();
	}

	/**
	 * Returns the standard input as a stream.
	 *
	 * @return the standard input as a stream
	 */
	public static InputStream stream() {
		return PIPE.in;
	}

	/**
	 * Reads one line, blocking until it is complete. A line ends at "\n"; a "\r" before it is removed,
	 * so input with Windows line endings reads the same. A "\r" alone does not end a line: neither the
	 * page nor the test runner sends one.
	 *
	 * The method is synchronized, so that concurrent readers (e.g., readLine operations in concurrent
	 * sessions) each get whole lines, as with {@code Console.readLine} on the JVM.
	 *
	 * @return the line without its terminator, or {@code null} at the end of the input
	 * @throws IOException if the input could not be read
	 */
	public static synchronized String readLine()
		throws IOException {
		ByteArrayOutputStream line = new ByteArrayOutputStream();
		int c;
		while( (c = PIPE.in.read()) != -1 && c != '\n' ) {
			line.write( c );
		}
		if( c == -1 && line.size() == 0 ) {
			return null;
		}
		String s = new String( line.toByteArray(), StandardCharsets.UTF_8 );
		return s.endsWith( "\r" ) ? s.substring( 0, s.length() - 1 ) : s;
	}

	/*
	 * The methods below are the targets of the standard input rewrites in JolieCompatPlugin. Their
	 * first parameter is the receiver of the call they replace, which is not needed here.
	 */

	/**
	 * Replaces {@code Channels.newInputStream( new FileInputStream( FileDescriptor.in ).getChannel() )}
	 * in the Console service's input thread.
	 *
	 * @param ignoredChannel the channel of the replaced call (always null after the rewrite)
	 * @return the standard input as a stream
	 */
	public static InputStream newInputStream( Object ignoredChannel ) {
		return stream();
	}

	/**
	 * Replaces {@code System.console().readLine()} in the Console service.
	 *
	 * @param ignoredConsole the console of the replaced call
	 * @return the line read, or {@code null} at the end of the input
	 * @throws IOError if the input could not be read, as {@code Console.readLine} does
	 */
	public static String consoleReadLine( Object ignoredConsole ) {
		try {
			return readLine();
		} catch( IOException e ) {
			throw new IOError( e );
		}
	}

	/**
	 * Replaces {@code System.console().readPassword()} in the Console service. A browser has no
	 * terminal echo to turn off, so this reads a plain line: hiding the input is up to the page.
	 *
	 * @param ignoredConsole the console of the replaced call
	 * @return the line read, or {@code null} at the end of the input
	 * @throws IOError if the input could not be read, as {@code Console.readPassword} does
	 */
	public static char[] consoleReadPassword( Object ignoredConsole ) {
		String s = consoleReadLine( ignoredConsole );
		return s == null ? null : s.toCharArray();
	}
}
