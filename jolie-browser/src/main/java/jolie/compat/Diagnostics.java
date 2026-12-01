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

import java.io.InputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.TimeZone;
import jolie.net.CommMessage;
import jolie.net.http.HttpUtils;
import jolie.runtime.Value;
import joliex.util.StringUtils;

/**
 * Quick checks of the browser platform, exported to the page through {@code JolieJS.probe} and
 * {@code JolieJS.probeThreads}. They do not replace the test suite: they exercise, in isolation and
 * in a few milliseconds, the platform gaps that the compatibility layer fills (charsets, embedded
 * resources, Java services called through reflection, the time zone), so that a broken build can be
 * narrowed down without running a Jolie program.
 *
 * @author Santino Paja
 */
public final class Diagnostics {
	private Diagnostics() {}

	private interface Check {
		Object run()
			throws Exception;
	}

	/**
	 * Runs the platform checks.
	 *
	 * @return one line per check: {@code "<name>: <result>"}, or {@code "<name>: FAIL <exception>"}
	 */
	public static String selfCheck() {
		StringBuilder sb = new StringBuilder();

		// Charsets. TeaVM's Charset.toString is wrong; JolieCompatPlugin redirects it to name()
		check( sb, "Charset.toString", () -> StandardCharsets.UTF_8.toString() );
		check( sb, "getBytes ISO-8859-1", () -> "aé".getBytes( "ISO-8859-1" ).length );
		check( sb, "getBytes US-ASCII", () -> "a".getBytes( "US-ASCII" ).length );
		check( sb, "URLEncoder", () -> URLEncoder.encode( "a b/é", "UTF-8" ) );
		check( sb, "URLDecoder", () -> URLDecoder.decode( "a+b%C3%A9", "UTF-8" ) );
		check( sb, "http DEFAULT_CONTENT_CHARSET", () -> HttpUtils.DEFAULT_CONTENT_CHARSET );

		/*
		 * A resource of the http protocol, embedded at build time by JolieResourceSupplier. The lookup goes
		 * through Resources, like every class loader resource lookup after the rewrite.
		 */
		check( sb, "resource http-content-type-charset.txt", () -> {
			try( InputStream in =
				ClassLoader.getSystemClassLoader().getResourceAsStream( "http-content-type-charset.txt" ) ) {
				return in == null ? "missing" : "found";
			}
		} );

		/*
		 * An operation of a Java service, invoked the way the interpreter does: callOperation finds the
		 * method through reflection, which depends on JolieReflectionSupplier.
		 */
		check( sb, "StringUtils.startsWith", () -> {
			Value req = Value.create( "Jolie" );
			req.getFirstChild( "prefix" ).setValue( "Jo" );
			CommMessage r = new StringUtils().callOperation( CommMessage.createRequest( "startsWith", "/", req ) );
			return r.isFault() ? "fault " + r.fault() : r.value().strValue();
		} );

		// The time zone, detected from the browser (TeaVM property java.util.TimeZone.autodetect)
		check( sb, "default timezone", () -> TimeZone.getDefault().getID()
			+ " offset=" + TimeZone.getDefault().getRawOffset() / 3600000 + "h" );
		return sb.toString();
	}

	/**
	 * Measures the cost of TeaVM's threads, which are coroutines on the single JavaScript thread of the
	 * worker: starting and joining a thread, and a wait/notify round trip between two threads. The
	 * results are written to the page output by a background thread, so this method returns at once.
	 */
	public static void threadTimings() {
		new Thread( () -> {
			final int n = 200;

			long t0 = System.currentTimeMillis();
			for( int i = 0; i < n; i++ ) {
				Thread t = new Thread( () -> {
				} );
				t.start();
				try {
					t.join();
				} catch( InterruptedException e ) {
					// Nothing interrupts these threads
				}
			}
			long t1 = System.currentTimeMillis();
			Output.write( "thread start+join: " + (t1 - t0) / (double) n + " ms each\n" );

			/*
			 * Ping-pong on a shared flag: this thread sets it and waits until the other thread has cleared it,
			 * n times. Each iteration is one round trip through wait/notify.
			 */
			final Object lock = new Object();
			final boolean[] turn = { false };
			Thread other = new Thread( () -> {
				for( int i = 0; i < n; i++ ) {
					synchronized( lock ) {
						while( !turn[ 0 ] ) {
							try {
								lock.wait();
							} catch( InterruptedException e ) {
								// Nothing interrupts these threads
							}
						}
						turn[ 0 ] = false;
						lock.notifyAll();
					}
				}
			} );
			other.start();

			long t2 = System.currentTimeMillis();
			for( int i = 0; i < n; i++ ) {
				synchronized( lock ) {
					turn[ 0 ] = true;
					lock.notifyAll();
					while( turn[ 0 ] ) {
						try {
							lock.wait();
						} catch( InterruptedException e ) {
							// Nothing interrupts these threads
						}
					}
				}
			}
			long t3 = System.currentTimeMillis();
			Output.write( "wait/notify round trip: " + (t3 - t2) / (double) n + " ms each\n" );
		} ).start();
	}

	/*
	 * Runs one check and appends its line. Throwable is caught, not only Exception, because a missing
	 * platform feature often shows up as an Error (e.g., a failed class initialisation).
	 */
	private static void check( StringBuilder sb, String name, Check c ) {
		sb.append( name ).append( ": " );
		try {
			sb.append( c.run() );
		} catch( Throwable e ) {
			sb.append( "FAIL " ).append( e.getClass().getName() ).append( ' ' ).append( e.getMessage() );
		}
		sb.append( '\n' );
	}
}
