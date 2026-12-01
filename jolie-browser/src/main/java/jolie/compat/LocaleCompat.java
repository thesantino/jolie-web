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

import java.util.Locale;

/**
 * The replacement of {@code Locale.forLanguageTag}, which TeaVM's class library lacks.
 * JolieCompatPlugin redirects every call here.
 *
 * Only the parts of a BCP 47 language tag that TeaVM's {@code Locale} can represent are kept: the
 * language and the region. A script subtag (e.g., "Hant" in "zh-Hant-TW") is skipped, and variants
 * and extensions are ignored.
 *
 * @author Santino Paja
 */
public final class LocaleCompat {
	private LocaleCompat() {}

	/**
	 * Replaces {@code Locale.forLanguageTag( String )}.
	 *
	 * @param tag a language tag, e.g. "en", "en-US" or "zh-Hant-TW"
	 * @return the locale for the language and region of the tag; English for a {@code null} or empty
	 *         tag (where the JDK throws, or returns the root locale)
	 */
	public static Locale forLanguageTag( String tag ) {
		if( tag == null || tag.isEmpty() ) {
			return Locale.ENGLISH;
		}
		String[] p = tag.split( "-" );
		/*
		 * After the language, a 4-letter subtag is a script and is skipped; the region is the next subtag,
		 * if it has 2 letters or 3 digits (e.g., "US" or "419").
		 */
		int i = 1;
		if( i < p.length && p[ i ].length() == 4 ) {
			i++;
		}
		if( i < p.length && isRegion( p[ i ] ) ) {
			return new Locale( p[ 0 ], p[ i ] );
		}
		return new Locale( p[ 0 ] );
	}

	private static boolean isRegion( String s ) {
		if( s.length() == 2 ) {
			return Character.isLetter( s.charAt( 0 ) ) && Character.isLetter( s.charAt( 1 ) );
		}
		if( s.length() == 3 ) {
			for( int k = 0; k < 3; k++ ) {
				if( !Character.isDigit( s.charAt( k ) ) ) {
					return false;
				}
			}
			return true;
		}
		return false;
	}
}
