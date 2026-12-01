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

package org.teavm.classlib.java.util.concurrent;

import java.util.concurrent.TimeUnit;

/**
 * {@code java.util.concurrent.Semaphore}, which TeaVM 0.16's class library lacks, built on the Java
 * monitor of the semaphore. Fairness is not supported: the {@code fair} argument is ignored, and
 * waiting threads get permits in no particular order. The SemaphoreUtils service uses it.
 *
 * @author Santino Paja
 */
public class TSemaphore {
	/* May be negative, as in the JDK: a semaphore can be created with negative permits. */
	private int permits;

	/**
	 * Constructor.
	 *
	 * @param permits the initial number of permits, possibly negative
	 */
	public TSemaphore( int permits ) {
		this.permits = permits;
	}

	/**
	 * Constructor.
	 *
	 * @param permits the initial number of permits, possibly negative
	 * @param fair ignored: fairness is not supported
	 */
	public TSemaphore( int permits, boolean fair ) {
		this( permits );
	}

	/**
	 * Takes a permit, waiting until one is available.
	 *
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	public void acquire()
		throws InterruptedException {
		acquire( 1 );
	}

	/**
	 * Takes permits, waiting until enough are available.
	 *
	 * @param n the number of permits
	 * @throws InterruptedException if the waiting thread is interrupted
	 * @throws IllegalArgumentException if {@code n} is negative
	 */
	public synchronized void acquire( int n )
		throws InterruptedException {
		checkNotNegative( n );
		while( permits < n ) {
			wait();
		}
		permits -= n;
	}

	/**
	 * Takes a permit, waiting until one is available; interrupts do not stop the wait.
	 */
	public void acquireUninterruptibly() {
		acquireUninterruptibly( 1 );
	}

	/**
	 * Takes permits, waiting until enough are available. Interrupts do not stop the wait; the thread's
	 * interrupt status is set again once the permits are taken, as in the JDK.
	 *
	 * @param n the number of permits
	 * @throws IllegalArgumentException if {@code n} is negative
	 */
	public synchronized void acquireUninterruptibly( int n ) {
		checkNotNegative( n );
		boolean interrupted = false;
		while( permits < n ) {
			try {
				wait();
			} catch( InterruptedException e ) {
				interrupted = true;
			}
		}
		permits -= n;
		if( interrupted ) {
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * Takes a permit only if one is available.
	 *
	 * @return {@code true} if the permit was taken
	 */
	public boolean tryAcquire() {
		return tryAcquire( 1 );
	}

	/**
	 * Takes permits only if enough are available.
	 *
	 * @param n the number of permits
	 * @return {@code true} if the permits were taken
	 * @throws IllegalArgumentException if {@code n} is negative
	 */
	public synchronized boolean tryAcquire( int n ) {
		checkNotNegative( n );
		if( permits < n ) {
			return false;
		}
		permits -= n;
		return true;
	}

	/**
	 * Takes a permit if one becomes available within the given time.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return {@code true} if the permit was taken
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	public boolean tryAcquire( long timeout, TimeUnit unit )
		throws InterruptedException {
		return tryAcquire( 1, timeout, unit );
	}

	/**
	 * Takes permits if enough become available within the given time.
	 *
	 * @param n the number of permits
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return {@code true} if the permits were taken
	 * @throws InterruptedException if the waiting thread is interrupted
	 * @throws IllegalArgumentException if {@code n} is negative
	 */
	public synchronized boolean tryAcquire( int n, long timeout, TimeUnit unit )
		throws InterruptedException {
		checkNotNegative( n );
		long deadline = System.currentTimeMillis() + unit.toMillis( timeout );
		while( permits < n ) {
			long left = deadline - System.currentTimeMillis();
			if( left <= 0 ) {
				return false;
			}
			wait( left );
		}
		permits -= n;
		return true;
	}

	/**
	 * Returns a permit.
	 */
	public void release() {
		release( 1 );
	}

	/**
	 * Returns permits, waking up the waiting threads.
	 *
	 * @param n the number of permits
	 * @throws IllegalArgumentException if {@code n} is negative
	 */
	public synchronized void release( int n ) {
		checkNotNegative( n );
		permits += n;
		notifyAll();
	}

	/**
	 * Returns the number of available permits.
	 *
	 * @return the number of available permits, possibly negative
	 */
	public synchronized int availablePermits() {
		return permits;
	}

	/**
	 * Takes all the available permits, as in the JDK: if the number is negative, the permits are reset
	 * to zero and the negative number is returned.
	 *
	 * @return the number of permits taken, or, if negative, the number released
	 */
	public synchronized int drainPermits() {
		int drained = permits;
		permits = 0;
		return drained;
	}

	@Override
	public synchronized String toString() {
		return super.toString() + "[Permits = " + permits + "]";
	}

	private static void checkNotNegative( int n ) {
		if( n < 0 ) {
			throw new IllegalArgumentException();
		}
	}
}
