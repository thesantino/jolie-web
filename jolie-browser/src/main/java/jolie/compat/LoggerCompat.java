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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Logger levels for the browser build. TeaVM's {@code java.util.logging} does not filter by level:
 * every message would reach the console (e.g., the debug messages of the activation library). So
 * the levels set with {@code Logger.setLevel} are kept here, and checked the way the JDK does: the
 * logger's own level, else the level of its nearest ancestor by name ("a.b" for "a.b.c"), else
 * INFO, the JDK's default root level.
 *
 * Only the calls Jolie's interpreter uses are filtered: {@code setLevel}, {@code isLoggable} and
 * {@code log( LogRecord )} are redirected here by JolieCompatPlugin. Messages logged with the other
 * methods (e.g., {@code info( String )} or {@code log( Level, String )}) are not filtered.
 *
 * @author Santino Paja
 */
public final class LoggerCompat {
	/* The levels set explicitly, by logger name ("" for the root logger). */
	private static final Map< String, Level > LEVELS = new ConcurrentHashMap<>();
	private static final Level DEFAULT = Level.INFO;

	private LoggerCompat() {}

	/**
	 * Replaces {@code Logger.setLevel( Level )}.
	 *
	 * @param logger the logger of the replaced call
	 * @param level the new level, or {@code null} to inherit the level of the logger's ancestors
	 */
	public static void setLevel( Logger logger, Level level ) {
		if( level == null ) {
			LEVELS.remove( name( logger ) );
		} else {
			LEVELS.put( name( logger ), level );
		}
	}

	/**
	 * Replaces {@code Logger.isLoggable( Level )}.
	 *
	 * @param logger the logger of the replaced call
	 * @param level the level of a message
	 * @return {@code true} if a message of that level would be logged
	 */
	public static boolean isLoggable( Logger logger, Level level ) {
		Level effective = effective( name( logger ) );
		return effective != Level.OFF && level.intValue() >= effective.intValue();
	}

	/**
	 * Replaces {@code Logger.log( LogRecord )}: the record is logged only if its level passes. The call
	 * to {@code Logger.log} here is not redirected, since the rule excludes this class.
	 *
	 * @param logger the logger of the replaced call
	 * @param record the record to log
	 */
	public static void log( Logger logger, LogRecord record ) {
		if( isLoggable( logger, record.getLevel() ) ) {
			logger.log( record );
		}
	}

	private static String name( Logger logger ) {
		String n = logger.getName();
		return n == null ? "" : n;
	}

	/*
	 * Returns the level that applies to a logger: its own, else the nearest ancestor's, else DEFAULT.
	 */
	private static Level effective( String name ) {
		String n = name;
		while( true ) {
			Level l = LEVELS.get( n );
			if( l != null ) {
				return l;
			}
			if( n.isEmpty() ) {
				return DEFAULT;
			}
			int dot = n.lastIndexOf( '.' );
			n = dot < 0 ? "" : n.substring( 0, dot );
		}
	}
}
