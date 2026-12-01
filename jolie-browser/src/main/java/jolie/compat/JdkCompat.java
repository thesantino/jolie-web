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
import java.util.Iterator;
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
	private JdkCompat() {}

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
			Charset.forName( charsetName );
			return true;
		} catch( IllegalArgumentException e ) {
			// IllegalCharsetNameException and UnsupportedCharsetException both extend it
			return false;
		}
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
