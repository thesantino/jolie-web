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

import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import jolie.compat.Output;

/**
 * Output stream used by the browser build to redirect System.out and System.err to the page.
 *
 * The bytes are decoded as UTF-8 and forwarded to the page output, with the configured prefix at
 * the start of each line. Incomplete multibyte sequences are retained between writes, since a
 * character may be split across multiple calls to write().
 *
 * @author Santino Paja
 */
public class PageOutputStream extends OutputStream {
	/*
	 * Prefix added at the start of every line, e.g. "" for standard output and "[err] " for standard
	 * error. It marks each line individually, however the writes split the text, so that the page and
	 * the test runner can tell the streams apart line by line.
	 */
	private final String prefix;

	/*
	 * Decoder shared between writes so that incomplete UTF-8 sequences can be completed when subsequent
	 * bytes arrive.
	 */
	private final CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
		.onMalformedInput( CodingErrorAction.REPLACE )
		.onUnmappableCharacter( CodingErrorAction.REPLACE );

	/*
	 * Bytes left over from the previous write because they did not form a complete UTF-8 sequence.
	 */
	private byte[] pending = new byte[ 0 ];

	/*
	 * Whether the next character written starts a new line, and so needs the prefix.
	 */
	private boolean atLineStart = true;

	/**
	 * Creates an output stream with the given prefix.
	 *
	 * @param prefix text prepended to each line of output
	 */
	public PageOutputStream( String prefix ) {
		this.prefix = prefix;
	}

	@Override
	public void write( int b ) {
		write( new byte[] { (byte) b }, 0, 1 );
	}

	/**
	 * Decodes and forwards the supplied bytes to the page output. Incomplete UTF-8 sequences are
	 * retained for the next write instead of being decoded as replacement characters.
	 *
	 * @param b the byte array
	 * @param off the starting offset in the array
	 * @param len the number of bytes to write
	 */
	@Override
	public synchronized void write( byte[] b, int off, int len ) {
		if( len > 0 ) {
			byte[] data = new byte[ pending.length + len ];
			System.arraycopy( pending, 0, data, 0, pending.length );
			System.arraycopy( b, off, data, pending.length, len );

			ByteBuffer input = ByteBuffer.wrap( data );
			CharBuffer output = CharBuffer.allocate( data.length );
			decoder.decode( input, output, false );

			pending = new byte[ input.remaining() ];
			input.get( pending );

			output.flip();
			if( output.hasRemaining() ) {
				Output.write( withPrefixes( output.toString() ) );
			}
		}
	}

	/*
	 * Inserts the prefix at the start of every line of the text. A line may begin in one write and end
	 * in a later one, so whether the text starts a line is carried over between calls.
	 */
	private String withPrefixes( String text ) {
		if( prefix.isEmpty() ) {
			return text;
		}
		StringBuilder result = new StringBuilder( text.length() + prefix.length() );
		for( int i = 0; i < text.length(); i++ ) {
			char c = text.charAt( i );
			if( atLineStart ) {
				result.append( prefix );
				atLineStart = false;
			}
			result.append( c );
			if( c == '\n' ) {
				atLineStart = true;
			}
		}
		return result.toString();
	}
}
