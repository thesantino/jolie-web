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
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * {@code java.util.concurrent.locks.ReentrantReadWriteLock}, which TeaVM's class library lacks.
 *
 * It is simplified: the read lock and the write lock are the same exclusive, reentrant lock. This
 * is always safe, since readers are excluded from each other only more than necessary, and enough
 * here: TeaVM runs one thread at a time anyway. Two differences from the JDK follow. Code that
 * relies on several threads holding the read lock at once, e.g. a reader waiting for another
 * reader, would deadlock. And a thread holding the read lock can also take the write lock, which
 * deadlocks in the JDK.
 *
 * @author Santino Paja
 */
public class TReentrantReadWriteLock implements TReadWriteLock {
	private final ReentrantLock shared = new ReentrantLock();
	private final ReadLock read = new ReadLock( shared );
	private final WriteLock write = new WriteLock( shared );

	/**
	 * Creates a lock.
	 */
	public TReentrantReadWriteLock() {}

	/**
	 * Creates a lock.
	 *
	 * @param fair ignored: fairness is not supported
	 */
	public TReentrantReadWriteLock( boolean fair ) {}

	/*
	 * The casts through Object are needed only by javac, which sees ReadLock as a TLock and not as a
	 * java.util.concurrent.locks.Lock; TeaVM compiles both names to the same class.
	 */
	@Override
	public Lock readLock() {
		return (Lock) (Object) read;
	}

	@Override
	public Lock writeLock() {
		return (Lock) (Object) write;
	}

	/**
	 * The read lock: a view of the shared lock.
	 */
	public static class ReadLock implements TLock {
		private final ReentrantLock l;

		ReadLock( ReentrantLock l ) {
			this.l = l;
		}

		@Override
		public void lock() {
			l.lock();
		}

		@Override
		public boolean tryLock() {
			return l.tryLock();
		}

		@Override
		public void unlock() {
			l.unlock();
		}

		@Override
		public TCondition newCondition() {
			return (TCondition) (Object) l.newCondition();
		}

		@Override
		public boolean tryLock( long t, TimeUnit u )
			throws InterruptedException {
			return l.tryLock( t, u );
		}
	}

	/**
	 * The write lock: the same view of the shared lock as the read lock.
	 */
	public static class WriteLock extends ReadLock {
		WriteLock( ReentrantLock l ) {
			super( l );
		}
	}
}
