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
 * {@code java.util.concurrent.CountDownLatch}, which TeaVM's class library lacks, built on the Java
 * monitor of the latch: threads wait until the count reaches zero.
 *
 * @author Santino Paja
 */
public class TCountDownLatch {
	private long count;

	/**
	 * Constructor.
	 *
	 * @param count the number of countDown calls before waiting threads are released
	 * @throws IllegalArgumentException if the count is negative
	 */
	public TCountDownLatch( int count ) {
		if( count < 0 ) {
			throw new IllegalArgumentException( "count < 0" );
		}
		this.count = count;
	}

	/**
	 * Decreases the count, releasing the waiting threads when it reaches zero. Does nothing if the
	 * count is already zero.
	 */
	public synchronized void countDown() {
		if( count > 0 && --count == 0 ) {
			notifyAll();
		}
	}

	/**
	 * Returns the current count.
	 *
	 * @return the current count
	 */
	public synchronized long getCount() {
		return count;
	}

	/**
	 * Waits until the count reaches zero.
	 *
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	public synchronized void await()
		throws InterruptedException {
		while( count > 0 ) {
			wait();
		}
	}

	/**
	 * Waits until the count reaches zero, at most for the given time.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return {@code true} if the count reached zero, {@code false} if the time ran out
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	public synchronized boolean await( long timeout, TimeUnit unit )
		throws InterruptedException {
		long deadline = System.currentTimeMillis() + unit.toMillis( timeout );
		while( count > 0 ) {
			long left = deadline - System.currentTimeMillis();
			if( left <= 0 ) {
				return false;
			}
			wait( left );
		}
		return true;
	}
}
