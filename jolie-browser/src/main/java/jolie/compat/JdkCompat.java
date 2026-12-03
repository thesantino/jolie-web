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

import java.io.File;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.AbstractSet;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentMap;
import java.util.function.BiFunction;
import java.util.SortedSet;
import java.util.function.Predicate;

/**
 * Replacements for single JDK methods that TeaVM lacks, or implements incorrectly, on classes it
 * otherwise supports. JolieCompatPlugin redirects each call site here; instance methods become
 * static methods taking the former receiver as their first argument.
 *
 * Each replacement follows the behaviour documented for the JDK method, so that the calling code
 * cannot tell the difference.
 *
 * @author Santino Paja
 */
public final class JdkCompat {
	/*
	 * The JDK's aliases of the charsets TeaVM has, by upper-case alias. TeaVM knows each charset only
	 * by its canonical name, so "UTF8" or "latin1", accepted by the JDK, were unsupported.
	 */
	private static final Map< String, String > CHARSET_ALIASES = new HashMap<>();

	static {
		alias( "UTF-8", "UTF8", "unicode-1-1-utf-8" );
		alias( "US-ASCII", "ASCII", "US", "ISO646-US", "ISO_646.irv:1991", "646", "ANSI_X3.4-1968",
			"ANSI_X3.4-1986", "IBM367", "cp367", "csASCII", "default", "iso-ir-6", "ascii7" );
		alias( "ISO-8859-1", "ISO8859_1", "ISO8859-1", "ISO_8859-1", "ISO_8859-1:1987", "ISO_8859_1", "8859_1",
			"latin1", "l1", "IBM819", "cp819", "819", "csISOLatin1", "iso-ir-100" );
		alias( "UTF-16", "UTF_16", "utf16", "unicode", "UnicodeBig" );
		alias( "UTF-16BE", "UTF_16BE", "ISO-10646-UCS-2", "X-UTF-16BE", "UnicodeBigUnmarked" );
		alias( "UTF-16LE", "UTF_16LE", "X-UTF-16LE", "UnicodeLittleUnmarked" );
		alias( "UTF-32", "UTF_32", "UTF32" );
		alias( "UTF-32BE", "UTF_32BE", "X-UTF-32BE" );
		alias( "UTF-32LE", "UTF_32LE", "X-UTF-32LE" );
	}

	/* The UTF-32 charsets, which TeaVM lacks (see Utf32Charset) */
	private static final Map< String, Charset > EXTRA_CHARSETS = new HashMap<>();

	static {
		EXTRA_CHARSETS.put( "UTF-32", new Utf32Charset( "UTF-32", false, "UTF_32", "UTF32" ) );
		EXTRA_CHARSETS.put( "UTF-32BE", new Utf32Charset( "UTF-32BE", false, "UTF_32BE", "X-UTF-32BE" ) );
		EXTRA_CHARSETS.put( "UTF-32LE", new Utf32Charset( "UTF-32LE", true, "UTF_32LE", "X-UTF-32LE" ) );
	}

	private static void alias( String canonical, String... aliases ) {
		for( String a : aliases ) {
			CHARSET_ALIASES.put( a.toUpperCase(), canonical );
		}
	}

	private JdkCompat() {}

	/**
	 * Replaces {@code Charset.forName( String )}, everywhere, also inside TeaVM's own classes (such as
	 * {@code String( byte[], String )} and {@code String.getBytes( String )}): the JDK's aliases of a
	 * charset are accepted as well as its canonical name, and the UTF-32 charsets are available too.
	 *
	 * @param charsetName the name or an alias of the charset
	 * @return the charset
	 * @throws IllegalArgumentException if the name is {@code null}
	 * @throws java.nio.charset.UnsupportedCharsetException if the charset is not available
	 */
	public static Charset charsetForName( String charsetName ) {
		if( charsetName == null ) {
			throw new IllegalArgumentException( "Null charset name" );
		}
		String canonical = CHARSET_ALIASES.get( charsetName.toUpperCase() );
		String name = canonical != null ? canonical : charsetName.toUpperCase();
		Charset extra = EXTRA_CHARSETS.get( name );
		return extra != null ? extra : Charset.forName( canonical != null ? canonical : charsetName );
	}

	/**
	 * Replaces {@code Charset.isSupported( String )}.
	 *
	 * @param charsetName the name of the charset
	 * @return {@code true} if the charset is available
	 * @throws IllegalArgumentException if the name is {@code null}, as in the JDK
	 */
	public static boolean charsetIsSupported( String charsetName ) {
		if( charsetName == null ) {
			throw new IllegalArgumentException( "Null charset name" );
		}
		try {
			charsetForName( charsetName );
			return true;
		} catch( IllegalArgumentException e ) {
			// IllegalCharsetNameException and UnsupportedCharsetException both extend it
			return false;
		}
	}

	/**
	 * Inserted by JolieCompatPlugin before every division and remainder of ints in the interpreter's
	 * classes: the JVM throws ArithmeticException for a zero divisor, while the JavaScript that TeaVM
	 * produces computes a result (0) and goes on. Jolie turns the exception into the
	 * ArithmeticException fault, which programs can handle.
	 *
	 * @param divisor the divisor of the division that follows
	 * @throws ArithmeticException if the divisor is zero
	 */
	public static void checkDivisor( int divisor ) {
		if( divisor == 0 ) {
			throw new ArithmeticException( "/ by zero" );
		}
	}

	/**
	 * As {@link #checkDivisor( int )}, for longs: TeaVM's long division fails with a JavaScript
	 * RangeError instead.
	 *
	 * @param divisor the divisor of the division that follows
	 * @throws ArithmeticException if the divisor is zero
	 */
	public static void checkDivisor( long divisor ) {
		if( divisor == 0 ) {
			throw new ArithmeticException( "/ by zero" );
		}
	}

	/**
	 * Replaces {@code Map.computeIfPresent}, on any map. When the function returns {@code null}, the
	 * JDK removes the key; TeaVM's ConcurrentHashMap instead keeps it, mapped to {@code null}, so that
	 * containsKey is true while get returns null. The interpreter's alias tracking (State) relies on
	 * the removal, and failed with a null dereference on the next variable access. For concurrent maps
	 * the same result is computed with compute, which TeaVM implements correctly; other maps are left
	 * to their own method.
	 *
	 * @param map the map of the replaced call
	 * @param key the key
	 * @param f computes the new value from the current one; {@code null} removes the key
	 * @param <K> the type of the keys
	 * @param <V> the type of the values
	 * @return the new value, or {@code null} if there is none
	 */
	public static < K, V > V mapComputeIfPresent( Map< K, V > map, K key,
		BiFunction< ? super K, ? super V, ? extends V > f ) {
		Objects.requireNonNull( f );
		if( map instanceof ConcurrentMap ) {
			return map.compute( key, ( k, v ) -> v == null ? null : f.apply( k, v ) );
		}
		// Not redirected: JolieCompatPlugin excludes this class from the rule
		return map.computeIfPresent( key, f );
	}

	/**
	 * Replaces {@code Charset.toString()}. The JDK declares it final and returns the charset's name;
	 * TeaVM falls back to {@code Object.toString()}, which broke code that uses the string as a charset
	 * name.
	 *
	 * @param cs the charset of the replaced call
	 * @return the name of the charset
	 */
	public static String charsetToString( Charset cs ) {
		return cs.name();
	}

	/**
	 * Replaces {@code Collections.unmodifiableSortedSet( SortedSet )}.
	 *
	 * @param s the set to wrap
	 * @param <T> the type of the elements
	 * @return a read-only view of the set
	 * @throws NullPointerException if the set is {@code null}
	 */
	public static < T > SortedSet< T > unmodifiableSortedSet( SortedSet< T > s ) {
		if( s == null ) {
			throw new NullPointerException();
		}
		return new UnmodifiableSortedSet<>( s );
	}

	/**
	 * Replaces {@code File.toPath()}: TeaVM has both File and Path, but not this bridge between them.
	 *
	 * @param file the file of the replaced call
	 * @return the path of the file
	 */
	public static Path fileToPath( File file ) {
		return Paths.get( file.getPath() );
	}

	/**
	 * Replaces {@code Class.getResource( String )}. Resources have no URLs in the browser, as in
	 * {@link Resources#getResource}; code that needs a resource reads it as a stream instead.
	 *
	 * @param cls the class of the replaced call
	 * @param name the name of the resource
	 * @return always {@code null}
	 */
	public static URL classGetResource( Class< ? > cls, String name ) {
		return null;
	}

	/*
	 * A read-only view of a sorted set, as returned by the JDK method: every query is delegated to the
	 * set, every modification throws UnsupportedOperationException, and the subsets are read-only views
	 * too. The bulk modifications are overridden as well, because AbstractSet would only throw when
	 * there is something to change, while the JDK view always throws.
	 */
	private static final class UnmodifiableSortedSet< T > extends AbstractSet< T > implements SortedSet< T > {
		private final SortedSet< T > s;

		UnmodifiableSortedSet( SortedSet< T > s ) {
			this.s = s;
		}

		/*
		 * The iterator does not support remove: the default Iterator.remove throws.
		 */
		@Override
		public Iterator< T > iterator() {
			final Iterator< T > it = s.iterator();
			return new Iterator< T >() {
				@Override
				public boolean hasNext() {
					return it.hasNext();
				}

				@Override
				public T next() {
					return it.next();
				}
			};
		}

		@Override
		public int size() {
			return s.size();
		}

		@Override
		public boolean contains( Object o ) {
			return s.contains( o );
		}

		@Override
		public boolean add( T t ) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean remove( Object o ) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean addAll( Collection< ? extends T > c ) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean removeAll( Collection< ? > c ) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean retainAll( Collection< ? > c ) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean removeIf( Predicate< ? super T > filter ) {
			throw new UnsupportedOperationException();
		}

		@Override
		public void clear() {
			throw new UnsupportedOperationException();
		}

		@Override
		public Comparator< ? super T > comparator() {
			return s.comparator();
		}

		@Override
		public SortedSet< T > subSet( T from, T to ) {
			return new UnmodifiableSortedSet<>( s.subSet( from, to ) );
		}

		@Override
		public SortedSet< T > headSet( T to ) {
			return new UnmodifiableSortedSet<>( s.headSet( to ) );
		}

		@Override
		public SortedSet< T > tailSet( T from ) {
			return new UnmodifiableSortedSet<>( s.tailSet( from ) );
		}

		@Override
		public T first() {
			return s.first();
		}

		@Override
		public T last() {
			return s.last();
		}
	}
}
