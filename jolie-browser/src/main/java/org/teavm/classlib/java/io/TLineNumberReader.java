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

package org.teavm.classlib.java.io;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;

/**
 * {@code java.io.LineNumberReader}, which TeaVM 0.16's class library lacks. Jolie's parser reads
 * source files through it, so that errors can report their line.
 *
 * It behaves like the JDK class: "\n", "\r" and "\r\n" each count as one line terminator, and the
 * single-character reads return each of them as '\n'. The line number is the number of terminators
 * read; at the end of the input, a last line without a terminator counts too, as in JDK 18 and
 * later. As in the JDK, the bulk {@link #read(char[], int, int)} counts terminators but does not
 * translate them.
 *
 * Compared with the JDK 21 class on 200,000 random inputs and sequences of single-character reads,
 * line reads and marks: the characters, lines and line numbers are identical, except after a reset
 * to a mark taken before the end of the input, where the JDK does not count an unterminated last
 * line again and this class does. Bulk reads may return the characters in chunks of a different
 * size, as any Reader may.
 *
 * @author Santino Paja
 */
public class TLineNumberReader extends BufferedReader {
	private static final int NONE = -2;
	private static final int EOF = -1;

	private int lineNumber = 0;
	/* True after a '\r': a '\n' that follows belongs to the same terminator. */
	private boolean skipLF;
	/*
	 * True after readLine ended a line at '\r': the '\n' that may follow is then also removed from the
	 * characters returned by a bulk read, as in the JDK, where BufferedReader.readLine leaves that duty
	 * to the next read.
	 */
	private boolean dropLF;
	/* The last character read: NONE before the first one, EOF once the end of the input is reached. */
	private int prevChar = NONE;

	/* The state saved by mark, restored by reset. */
	private int markedLineNumber;
	private boolean markedSkipLF;
	private boolean markedDropLF;
	private int markedPrevChar;

	/**
	 * Constructor.
	 *
	 * @param in the reader to read from
	 */
	public TLineNumberReader( Reader in ) {
		super( in );
	}

	/**
	 * Constructor.
	 *
	 * @param in the reader to read from
	 * @param size the size of the buffer
	 */
	public TLineNumberReader( Reader in, int size ) {
		super( in, size );
	}

	/**
	 * Sets the current line number.
	 *
	 * @param lineNumber the new line number
	 */
	public void setLineNumber( int lineNumber ) {
		this.lineNumber = lineNumber;
	}

	/**
	 * Returns the current line number.
	 *
	 * @return the current line number
	 */
	public int getLineNumber() {
		return lineNumber;
	}

	/**
	 * Reads one character; a line terminator is returned as '\n'.
	 *
	 * @return the character read, or -1 at the end of the input
	 * @throws IOException if the underlying reader fails
	 */
	@Override
	public int read()
		throws IOException {
		synchronized( lock ) {
			dropLF = false;
			int c = super.read();
			if( skipLF ) {
				if( c == '\n' ) {
					c = super.read();
				}
				skipLF = false;
			}
			if( c == -1 ) {
				onEof();
				return -1;
			}
			prevChar = c;
			switch( c ) {
			case '\r':
				skipLF = true;
				lineNumber++;
				return '\n';
			case '\n':
				lineNumber++;
				return '\n';
			default:
				return c;
			}
		}
	}

	/**
	 * Reads characters into an array, counting the line terminators among them. The characters are not
	 * translated.
	 *
	 * @param cbuf the destination array
	 * @param off where to start storing characters
	 * @param len the maximum number of characters to read
	 * @return the number of characters read, or -1 at the end of the input
	 * @throws IOException if the underlying reader fails
	 */
	@Override
	public int read( char[] cbuf, int off, int len )
		throws IOException {
		synchronized( lock ) {
			if( len == 0 ) {
				return 0;
			}
			int n;
			if( dropLF ) {
				/*
				 * The previous readLine ended at '\r': a '\n' that follows is consumed here and not returned. Any
				 * other character is returned alone, which a read is allowed to do.
				 */
				dropLF = false;
				skipLF = false;
				int c = super.read();
				if( c == '\n' ) {
					n = super.read( cbuf, off, len );
				} else if( c == -1 ) {
					n = -1;
				} else {
					cbuf[ off ] = (char) c;
					n = 1;
				}
			} else {
				n = super.read( cbuf, off, len );
			}
			if( n == -1 ) {
				onEof();
				return -1;
			}
			for( int i = off; i < off + n; i++ ) {
				char c = cbuf[ i ];
				if( skipLF ) {
					skipLF = false;
					if( c == '\n' ) {
						continue;
					}
				}
				if( c == '\r' ) {
					skipLF = true;
					lineNumber++;
				} else if( c == '\n' ) {
					lineNumber++;
				}
				prevChar = c;
			}
			return n;
		}
	}

	/**
	 * Reads a line, without its terminator.
	 *
	 * @return the line, or {@code null} at the end of the input
	 * @throws IOException if the underlying reader fails
	 */
	@Override
	public String readLine()
		throws IOException {
		synchronized( lock ) {
			StringBuilder sb = null;
			int c;
			while( (c = read()) != -1 ) {
				if( c == '\n' ) {
					dropLF = prevChar == '\r';
					return sb == null ? "" : sb.toString();
				}
				if( sb == null ) {
					sb = new StringBuilder();
				}
				sb.append( (char) c );
			}
			// A last line without a terminator has already been counted by read()
			return sb == null ? null : sb.toString();
		}
	}

	/**
	 * Skips characters, counting the line terminators among them.
	 *
	 * @param n the number of characters to skip
	 * @return the number of characters skipped
	 * @throws IOException if the underlying reader fails
	 * @throws IllegalArgumentException if {@code n} is negative
	 */
	@Override
	public long skip( long n )
		throws IOException {
		if( n < 0 ) {
			throw new IllegalArgumentException( "skip() value is negative" );
		}
		synchronized( lock ) {
			long r = n;
			while( r > 0 && read() != -1 ) {
				r--;
			}
			return n - r;
		}
	}

	/**
	 * Marks the current position, with the line number and the pending terminator state.
	 *
	 * @param readAheadLimit how many characters may be read before the mark is lost
	 * @throws IOException if the underlying reader fails
	 */
	@Override
	public void mark( int readAheadLimit )
		throws IOException {
		synchronized( lock ) {
			// As in the JDK: a pending '\n' to skip takes one more character of read-ahead
			if( skipLF ) {
				readAheadLimit++;
			}
			super.mark( readAheadLimit );
			markedLineNumber = lineNumber;
			markedSkipLF = skipLF;
			markedDropLF = dropLF;
			markedPrevChar = prevChar;
		}
	}

	/**
	 * Returns to the marked position, restoring the line number.
	 *
	 * @throws IOException if there is no valid mark
	 */
	@Override
	public void reset()
		throws IOException {
		synchronized( lock ) {
			super.reset();
			lineNumber = markedLineNumber;
			skipLF = markedSkipLF;
			dropLF = markedDropLF;
			prevChar = markedPrevChar;
		}
	}

	/*
	 * At the end of the input, a last line without a terminator counts once (JDK 18 and later).
	 */
	private void onEof() {
		if( prevChar >= 0 && prevChar != '\n' && prevChar != '\r' ) {
			lineNumber++;
		}
		prevChar = EOF;
	}
}
