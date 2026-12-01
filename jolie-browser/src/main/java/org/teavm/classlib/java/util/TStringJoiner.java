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

package org.teavm.classlib.java.util;

/**
 * {@code java.util.StringJoiner}, which TeaVM 0.16's class library lacks. It behaves like the JDK
 * class: elements are joined with the delimiter, between the prefix and the suffix, and the empty
 * value is returned while no element has been added.
 *
 * @author Santino Paja
 */
public class TStringJoiner {
	private final String prefix;
	private final String delimiter;
	private final String suffix;
	/* The elements joined so far, without prefix and suffix; null while no element has been added. */
	private StringBuilder value;
	private String emptyValue;

	/**
	 * Creates a joiner without prefix and suffix.
	 *
	 * @param delimiter the text between two elements
	 * @throws NullPointerException if the delimiter is {@code null}
	 */
	public TStringJoiner( CharSequence delimiter ) {
		this( delimiter, "", "" );
	}

	/**
	 * Creates a joiner. Its empty value is initially the prefix followed by the suffix.
	 *
	 * @param delimiter the text between two elements
	 * @param prefix the text before the first element
	 * @param suffix the text after the last element
	 * @throws NullPointerException if any argument is {@code null}
	 */
	public TStringJoiner( CharSequence delimiter, CharSequence prefix, CharSequence suffix ) {
		if( delimiter == null || prefix == null || suffix == null ) {
			throw new NullPointerException();
		}
		this.delimiter = delimiter.toString();
		this.prefix = prefix.toString();
		this.suffix = suffix.toString();
		this.emptyValue = this.prefix + this.suffix;
	}

	/**
	 * Sets the text returned while no element has been added.
	 *
	 * @param emptyValue the text
	 * @return this joiner
	 * @throws NullPointerException if the text is {@code null}
	 */
	public TStringJoiner setEmptyValue( CharSequence emptyValue ) {
		if( emptyValue == null ) {
			throw new NullPointerException();
		}
		this.emptyValue = emptyValue.toString();
		return this;
	}

	/**
	 * Adds an element; {@code null} is added as "null", as in the JDK.
	 *
	 * @param element the element
	 * @return this joiner
	 */
	public TStringJoiner add( CharSequence element ) {
		if( value == null ) {
			value = new StringBuilder();
		} else {
			value.append( delimiter );
		}
		value.append( String.valueOf( element ) );
		return this;
	}

	/**
	 * Adds the elements of another joiner, without its prefix and suffix, as one element of this one.
	 * Nothing is added if the other joiner has no elements.
	 *
	 * @param other the other joiner
	 * @return this joiner
	 * @throws NullPointerException if the other joiner is {@code null}
	 */
	public TStringJoiner merge( TStringJoiner other ) {
		if( other == null ) {
			throw new NullPointerException();
		}
		if( other.value != null ) {
			add( other.value.toString() );
		}
		return this;
	}

	/**
	 * Returns the length of {@link #toString()}.
	 *
	 * @return the length of the joined text
	 */
	public int length() {
		return value == null ? emptyValue.length() : prefix.length() + value.length() + suffix.length();
	}

	/**
	 * Returns the joined text: prefix, elements and suffix, or the empty value if there are no
	 * elements.
	 *
	 * @return the joined text
	 */
	@Override
	public String toString() {
		return value == null ? emptyValue : prefix + value + suffix;
	}
}
