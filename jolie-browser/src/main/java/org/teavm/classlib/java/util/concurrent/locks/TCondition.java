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

package org.teavm.classlib.java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

/**
 * {@code java.util.concurrent.locks.Condition}, which TeaVM's class library lacks, reduced to the
 * methods the compiled code uses. Implemented by the conditions of {@link TReentrantLock}.
 *
 * @author Santino Paja
 */
public interface TCondition {
	/**
	 * Releases the lock and waits until signalled, then takes the lock again.
	 *
	 * @throws InterruptedException if the thread is interrupted while waiting
	 */
	void await()
		throws InterruptedException;

	/**
	 * Releases the lock and waits until signalled or until the time runs out, then takes the lock
	 * again.
	 *
	 * @param time the maximum time to wait
	 * @param unit the unit of the time
	 * @return {@code false} if the time ran out, {@code true} otherwise
	 * @throws InterruptedException if the thread is interrupted while waiting
	 */
	boolean await( long time, TimeUnit unit )
		throws InterruptedException;

	/**
	 * Wakes up one waiting thread.
	 */
	void signal();

	/**
	 * Wakes up all waiting threads.
	 */
	void signalAll();
}
