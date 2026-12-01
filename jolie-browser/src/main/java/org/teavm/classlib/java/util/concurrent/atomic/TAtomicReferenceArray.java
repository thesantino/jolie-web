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

package org.teavm.classlib.java.util.concurrent.atomic;

import java.util.Arrays;

/**
 * {@code java.util.concurrent.atomic.AtomicReferenceArray}, which TeaVM's class library lacks,
 * reduced to the methods the compiled code uses.
 *
 * Plain array accesses are enough for atomicity: TeaVM runs all threads on the single JavaScript
 * thread of the worker and switches between them only where a thread blocks, which never happens
 * inside these methods. So, e.g., the read and the write of {@link #compareAndSet} cannot be
 * separated by another thread.
 *
 * @param <E> the type of the elements
 * @author Santino Paja
 */
public class TAtomicReferenceArray< E > {
	private final Object[] array;

	/**
	 * Creates an array of the given length, with all elements {@code null}.
	 *
	 * @param length the length of the array
	 */
	public TAtomicReferenceArray( int length ) {
		array = new Object[ length ];
	}

	/**
	 * Creates an array with a copy of the given elements.
	 *
	 * @param source the elements to copy
	 */
	public TAtomicReferenceArray( E[] source ) {
		array = Arrays.copyOf( source, source.length, Object[].class );
	}

	/**
	 * Returns the length of the array.
	 *
	 * @return the length of the array
	 */
	public final int length() {
		return array.length;
	}

	/**
	 * Returns an element.
	 *
	 * @param i the index
	 * @return the element at that index
	 */
	@SuppressWarnings( "unchecked" )
	public final E get( int i ) {
		return (E) array[ i ];
	}

	/**
	 * Sets an element.
	 *
	 * @param i the index
	 * @param newValue the new element
	 */
	public final void set( int i, E newValue ) {
		array[ i ] = newValue;
	}

	/**
	 * Sets an element. The same as {@link #set}, since there are no memory orderings to relax.
	 *
	 * @param i the index
	 * @param newValue the new element
	 */
	public final void lazySet( int i, E newValue ) {
		array[ i ] = newValue;
	}

	/**
	 * Sets an element and returns the previous one.
	 *
	 * @param i the index
	 * @param newValue the new element
	 * @return the previous element
	 */
	@SuppressWarnings( "unchecked" )
	public final E getAndSet( int i, E newValue ) {
		E old = (E) array[ i ];
		array[ i ] = newValue;
		return old;
	}

	/**
	 * Sets an element if it is currently the expected one, compared by identity as in the JDK.
	 *
	 * @param i the index
	 * @param expect the expected element
	 * @param update the new element
	 * @return {@code true} if the element was set
	 */
	public final boolean compareAndSet( int i, E expect, E update ) {
		if( array[ i ] == expect ) {
			array[ i ] = update;
			return true;
		}
		return false;
	}

	/**
	 * The same as {@link #compareAndSet}: it never fails spuriously here.
	 *
	 * @param i the index
	 * @param expect the expected element
	 * @param update the new element
	 * @return {@code true} if the element was set
	 */
	public final boolean weakCompareAndSet( int i, E expect, E update ) {
		return compareAndSet( i, expect, update );
	}

	/**
	 * Returns the elements as text, as {@code Arrays.toString} does.
	 *
	 * @return the elements as text
	 */
	@Override
	public String toString() {
		return Arrays.toString( array );
	}
}
