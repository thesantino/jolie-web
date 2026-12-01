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

package org.teavm.classlib.java.security;

import java.util.Arrays;

/**
 * {@code java.security.MessageDigest}, which TeaVM 0.16's class library lacks. Only MD5 is
 * implemented, the only algorithm the upstream services use (MessageDigestService); any other name
 * throws NoSuchAlgorithmException, as an unknown algorithm does on the JVM.
 *
 * The public methods follow the JDK class, and subclasses implement the same engine methods as a
 * JDK MessageDigestSpi. The MD5 implementation was compared with the JDK's on 20,000 random inputs,
 * fed in random chunks: all digests are identical.
 *
 * @author Santino Paja
 */
public abstract class TMessageDigest {
	private final String algorithm;

	/**
	 * Constructor.
	 *
	 * @param algorithm the standard name of the algorithm
	 */
	protected TMessageDigest( String algorithm ) {
		this.algorithm = algorithm;
	}

	/**
	 * Returns a digest for the algorithm.
	 *
	 * @param algorithm the name of the algorithm, case-insensitive
	 * @return a new digest
	 * @throws TNoSuchAlgorithmException if the algorithm is not MD5
	 */
	public static TMessageDigest getInstance( String algorithm )
		throws TNoSuchAlgorithmException {
		if( algorithm != null && algorithm.equalsIgnoreCase( "MD5" ) ) {
			return new Md5();
		}
		throw new TNoSuchAlgorithmException( algorithm + " MessageDigest not available" );
	}

	/**
	 * Returns the name of the algorithm.
	 *
	 * @return the name of the algorithm
	 */
	public final String getAlgorithm() {
		return algorithm;
	}

	/**
	 * Adds a byte to the data being digested.
	 *
	 * @param input the byte
	 */
	public void update( byte input ) {
		engineUpdate( new byte[] { input }, 0, 1 );
	}

	/**
	 * Adds bytes to the data being digested.
	 *
	 * @param input the bytes
	 */
	public void update( byte[] input ) {
		engineUpdate( input, 0, input.length );
	}

	/**
	 * Adds part of an array to the data being digested.
	 *
	 * @param input the array
	 * @param offset where the part starts
	 * @param len the length of the part
	 * @throws IllegalArgumentException if the part is outside the array
	 */
	public void update( byte[] input, int offset, int len ) {
		if( offset < 0 || len < 0 || offset + len > input.length ) {
			throw new IllegalArgumentException( "Bad offset/length" );
		}
		engineUpdate( input, offset, len );
	}

	/**
	 * Completes the digest and resets the object for a new one.
	 *
	 * @return the digest
	 */
	public byte[] digest() {
		byte[] result = engineDigest();
		engineReset();
		return result;
	}

	/**
	 * Adds bytes, then completes the digest and resets the object.
	 *
	 * @param input the last bytes of the data
	 * @return the digest
	 */
	public byte[] digest( byte[] input ) {
		update( input );
		return digest();
	}

	/**
	 * Discards the data added so far.
	 */
	public void reset() {
		engineReset();
	}

	/**
	 * Returns the length of the digest.
	 *
	 * @return the length of the digest in bytes
	 */
	public final int getDigestLength() {
		return engineGetDigestLength();
	}

	/**
	 * Compares two digests.
	 *
	 * @param a a digest
	 * @param b another digest
	 * @return {@code true} if the digests are equal
	 */
	public static boolean isEqual( byte[] a, byte[] b ) {
		return Arrays.equals( a, b );
	}

	@Override
	public String toString() {
		return algorithm + " Message Digest from jolie-browser";
	}

	/* The engine methods, as in the JDK's MessageDigestSpi. */
	protected abstract void engineUpdate( byte[] input, int offset, int len );

	protected abstract byte[] engineDigest();

	protected abstract void engineReset();

	protected abstract int engineGetDigestLength();

	/*
	 * MD5, as specified in RFC 1321: the data is processed in blocks of 64 bytes; the last block is
	 * padded with a 1 bit, zeros and the data length in bits.
	 */
	private static final class Md5 extends TMessageDigest {
		/* The per-round shift amounts of RFC 1321. */
		private static final int[] S = {
			7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22,
			5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20,
			4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23,
			6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21 };
		/* floor(abs(sin(i + 1)) * 2^32), as listed in RFC 1321. */
		private static final int[] K = {
			0xd76aa478, 0xe8c7b756, 0x242070db, 0xc1bdceee,
			0xf57c0faf, 0x4787c62a, 0xa8304613, 0xfd469501,
			0x698098d8, 0x8b44f7af, 0xffff5bb1, 0x895cd7be,
			0x6b901122, 0xfd987193, 0xa679438e, 0x49b40821,
			0xf61e2562, 0xc040b340, 0x265e5a51, 0xe9b6c7aa,
			0xd62f105d, 0x02441453, 0xd8a1e681, 0xe7d3fbc8,
			0x21e1cde6, 0xc33707d6, 0xf4d50d87, 0x455a14ed,
			0xa9e3e905, 0xfcefa3f8, 0x676f02d9, 0x8d2a4c8a,
			0xfffa3942, 0x8771f681, 0x6d9d6122, 0xfde5380c,
			0xa4beea44, 0x4bdecfa9, 0xf6bb4b60, 0xbebfbc70,
			0x289b7ec6, 0xeaa127fa, 0xd4ef3085, 0x04881d05,
			0xd9d4d039, 0xe6db99e5, 0x1fa27cf8, 0xc4ac5665,
			0xf4292244, 0x432aff97, 0xab9423a7, 0xfc93a039,
			0x655b59c3, 0x8f0ccc92, 0xffeff47d, 0x85845dd1,
			0x6fa87e4f, 0xfe2ce6e0, 0xa3014314, 0x4e0811a1,
			0xf7537e82, 0xbd3af235, 0x2ad7d2bb, 0xeb86d391 };

		/* The state (A, B, C, D), the current partial block and the total length of the data. */
		private final int[] h = new int[ 4 ];
		private final byte[] block = new byte[ 64 ];
		private int blockLen;
		private long totalLen;

		Md5() {
			super( "MD5" );
			engineReset();
		}

		@Override
		protected void engineReset() {
			h[ 0 ] = 0x67452301;
			h[ 1 ] = 0xefcdab89;
			h[ 2 ] = 0x98badcfe;
			h[ 3 ] = 0x10325476;
			blockLen = 0;
			totalLen = 0;
		}

		@Override
		protected int engineGetDigestLength() {
			return 16;
		}

		@Override
		protected void engineUpdate( byte[] input, int offset, int len ) {
			totalLen += len;
			for( int i = 0; i < len; i++ ) {
				block[ blockLen++ ] = input[ offset + i ];
				if( blockLen == 64 ) {
					processBlock();
					blockLen = 0;
				}
			}
		}

		/*
		 * Pads the data (0x80, zeros, then the length in bits, little-endian) and returns the state as 16
		 * bytes, little-endian. If the padding does not fit in the current block, it spills into one more.
		 */
		@Override
		protected byte[] engineDigest() {
			long bitLen = totalLen * 8;
			block[ blockLen++ ] = (byte) 0x80;
			if( blockLen > 56 ) {
				while( blockLen < 64 ) {
					block[ blockLen++ ] = 0;
				}
				processBlock();
				blockLen = 0;
			}
			while( blockLen < 56 ) {
				block[ blockLen++ ] = 0;
			}
			for( int i = 0; i < 8; i++ ) {
				block[ 56 + i ] = (byte) (bitLen >>> (8 * i));
			}
			processBlock();
			byte[] out = new byte[ 16 ];
			for( int i = 0; i < 4; i++ ) {
				for( int j = 0; j < 4; j++ ) {
					out[ 4 * i + j ] = (byte) (h[ i ] >>> (8 * j));
				}
			}
			return out;
		}

		/*
		 * The compression function: four rounds of 16 operations over the 16 little-endian words of the
		 * block.
		 */
		private void processBlock() {
			int[] m = new int[ 16 ];
			for( int i = 0; i < 16; i++ ) {
				m[ i ] = (block[ 4 * i ] & 0xff) | (block[ 4 * i + 1 ] & 0xff) << 8
					| (block[ 4 * i + 2 ] & 0xff) << 16 | (block[ 4 * i + 3 ] & 0xff) << 24;
			}
			int a = h[ 0 ], b = h[ 1 ], c = h[ 2 ], d = h[ 3 ];
			for( int i = 0; i < 64; i++ ) {
				int f, g;
				if( i < 16 ) {
					f = (b & c) | (~b & d);
					g = i;
				} else if( i < 32 ) {
					f = (d & b) | (~d & c);
					g = (5 * i + 1) % 16;
				} else if( i < 48 ) {
					f = b ^ c ^ d;
					g = (3 * i + 5) % 16;
				} else {
					f = c ^ (b | ~d);
					g = (7 * i) % 16;
				}
				int tmp = d;
				d = c;
				c = b;
				b = b + Integer.rotateLeft( a + f + K[ i ] + m[ g ], S[ i ] );
				a = tmp;
			}
			h[ 0 ] += a;
			h[ 1 ] += b;
			h[ 2 ] += c;
			h[ 3 ] += d;
		}
	}
}
