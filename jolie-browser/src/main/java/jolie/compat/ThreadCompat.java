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

import java.util.HashSet;
import java.util.Set;
import jolie.ExecutionThread;

/**
 * Replacements for {@code Thread} methods that TeaVM's class library lacks, or implements
 * differently from the JDK, and for the interpreter's check for killed threads (see
 * {@link #isKilled}). JolieCompatPlugin redirects the calls here, on {@code Thread} and its
 * subclasses alike.
 *
 * @author Santino Paja
 */
public final class ThreadCompat {
	/* Threads started through start(), until they are found ended (see isAlive and join). */
	private static final Set< Thread > STARTED = new HashSet<>();

	private ThreadCompat() {}

	/**
	 * Replaces {@code Thread.start}, so that {@link #isAlive} can tell a started thread from one that
	 * never was. In TeaVM a new thread counts as alive from its creation, not from its start, so
	 * {@code isAlive} is true for a thread that is never started, and {@code join} on it waits forever.
	 * ExecService does exactly this with its StreamGobbler, which it starts only when the output is
	 * echoed but always checks and joins.
	 *
	 * @param t the thread of the replaced call
	 */
	public static void start( Thread t ) {
		synchronized( STARTED ) {
			STARTED.add( t );
		}
		t.start();
	}

	/**
	 * Replaces {@code Thread.isAlive}: as in the JDK, a thread is alive if it has been started and has
	 * not ended yet. Only threads started through {@link #start} count as started.
	 *
	 * @param t the thread of the replaced call
	 * @return {@code true} if the thread is alive
	 */
	public static boolean isAlive( Thread t ) {
		synchronized( STARTED ) {
			if( !STARTED.contains( t ) ) {
				return false;
			}
			if( t.isAlive() ) {
				return true;
			}
			STARTED.remove( t );
			return false;
		}
	}

	/**
	 * Replaces {@code Thread.join}: as in the JDK, it returns at once for a thread that has not been
	 * started.
	 *
	 * @param t the thread of the replaced call
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	public static void join( Thread t )
		throws InterruptedException {
		boolean started;
		synchronized( STARTED ) {
			started = STARTED.contains( t );
		}
		if( started ) {
			t.join();
			synchronized( STARTED ) {
				STARTED.remove( t );
			}
		}
	}

	/**
	 * Replaces {@code ExecutionThread.isKilled()}, which the interpreter checks in every loop and
	 * between the steps of a process, with a chance for other threads to run first. TeaVM's threads are
	 * coroutines that switch only where a thread blocks, so a loop that never blocks (e.g.
	 * {@code while( true ) { nullProcess }}) would keep the worker forever: the parallel branch that
	 * should stop it, or a fault that should end it, would never run. {@code Thread.yield} is cheap in
	 * TeaVM: it switches only every 30 calls, and only if the thread has run for more than 100 ms.
	 *
	 * @param t the thread of the replaced call
	 * @return {@code true} if the thread has been killed
	 */
	public static boolean isKilled( ExecutionThread t ) {
		Thread.yield();
		return t.isKilled();
	}

	/**
	 * Replaces {@code Thread.setContextClassLoader}. The interpreter sets the class loader of every
	 * thread it starts, so that code running in it loads classes through the program's
	 * {@code JolieClassLoader}. No class is loaded at run time in the browser (see
	 * {@link ClassLoaderCompat}), so the call does nothing.
	 *
	 * @param t the thread of the replaced call
	 * @param l the class loader to set
	 */
	public static void setContextClassLoader( Thread t, ClassLoader l ) {}
}
