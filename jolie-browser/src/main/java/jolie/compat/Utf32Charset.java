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

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CoderResult;

/**
 * The UTF-32 charsets (UTF-32, UTF-32BE, UTF-32LE), which TeaVM lacks:
 * {@link JdkCompat#charsetForName} returns them. Libraries look them up even when they do not use
 * them (the YAML library, for files that start with a UTF-32 byte order mark), and a missing
 * charset makes them fail as they load. Each character is four bytes, big-endian unless the name
 * says LE; UTF-32 is decoded big-endian, as in the JDK when there is no byte order mark (a mark is
 * not interpreted here). Malformed input (a value outside the Unicode range, or a surrogate) is
 * reported as such.
 *
 * @author Santino Paja
 */
final class Utf32Charset extends Charset {
	private final boolean littleEndian;

	Utf32Charset( String name, boolean littleEndian, String... aliases ) {
		super( name, aliases );
		this.littleEndian = littleEndian;
	}

	@Override
	public boolean contains( Charset cs ) {
		// Every Unicode charset's characters can be encoded in UTF-32
		return cs.name().startsWith( "UTF-" ) || cs.name().equals( "US-ASCII" ) || cs.name().equals( "ISO-8859-1" );
	}

	@Override
	public CharsetDecoder newDecoder() {
		return new CharsetDecoder( this, 1f / 4, 1f ) {
			@Override
			protected CoderResult decodeLoop( ByteBuffer in, CharBuffer out ) {
				while( in.remaining() >= 4 ) {
					int pos = in.position();
					int b0 = in.get( pos ) & 0xff, b1 = in.get( pos + 1 ) & 0xff;
					int b2 = in.get( pos + 2 ) & 0xff, b3 = in.get( pos + 3 ) & 0xff;
					int cp = littleEndian
						? (b3 << 24) | (b2 << 16) | (b1 << 8) | b0
						: (b0 << 24) | (b1 << 16) | (b2 << 8) | b3;
					if( cp < 0 || cp > Character.MAX_CODE_POINT || (cp >= 0xD800 && cp <= 0xDFFF) ) {
						return CoderResult.malformedForLength( 4 );
					}
					int n = Character.charCount( cp );
					if( out.remaining() < n ) {
						return CoderResult.OVERFLOW;
					}
					out.put( Character.toChars( cp ) );
					in.position( pos + 4 );
				}
				return CoderResult.UNDERFLOW;
			}
		};
	}

	@Override
	public CharsetEncoder newEncoder() {
		byte[] replacement = littleEndian ? new byte[] { '?', 0, 0, 0 } : new byte[] { 0, 0, 0, '?' };
		return new CharsetEncoder( this, 4, 4, replacement ) {
			@Override
			protected CoderResult encodeLoop( CharBuffer in, ByteBuffer out ) {
				while( in.hasRemaining() ) {
					int pos = in.position();
					char c = in.get( pos );
					int cp;
					int n = 1;
					if( Character.isHighSurrogate( c ) ) {
						if( in.remaining() < 2 ) {
							return CoderResult.UNDERFLOW;
						}
						char d = in.get( pos + 1 );
						if( !Character.isLowSurrogate( d ) ) {
							return CoderResult.malformedForLength( 1 );
						}
						cp = Character.toCodePoint( c, d );
						n = 2;
					} else if( Character.isLowSurrogate( c ) ) {
						return CoderResult.malformedForLength( 1 );
					} else {
						cp = c;
					}
					if( out.remaining() < 4 ) {
						return CoderResult.OVERFLOW;
					}
					if( littleEndian ) {
						out.put( (byte) cp ).put( (byte) (cp >> 8) ).put( (byte) (cp >> 16) ).put( (byte) (cp >> 24) );
					} else {
						out.put( (byte) (cp >> 24) ).put( (byte) (cp >> 16) ).put( (byte) (cp >> 8) ).put( (byte) cp );
					}
					in.position( pos + n );
				}
				return CoderResult.UNDERFLOW;
			}
		};
	}
}
