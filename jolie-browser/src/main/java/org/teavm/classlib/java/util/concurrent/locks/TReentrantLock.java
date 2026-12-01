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
 * {@code java.util.concurrent.locks.ReentrantLock}, which TeaVM's class library lacks, built on the
 * Java monitor of the lock object ({@code synchronized}, {@code wait}, {@code notifyAll}), which
 * TeaVM supports. The interpreter uses it, e.g., for the condition it waits on until it exits.
 *
 * The lock records its owner and how many times the owner holds it. Fairness is not supported: the
 * {@code fair} argument is ignored, and waiting threads take the lock in no particular order.
 *
 * @author Santino Paja
 */
public class TReentrantLock implements TLock {
	/* The thread holding the lock, or null; guarded by the monitor of this object. */
	private Thread owner;
	private int holds;

	/**
	 * Creates a lock.
	 */
	public TReentrantLock() {}

	/**
	 * Creates a lock.
	 *
	 * @param fair ignored: fairness is not supported
	 */
	public TReentrantLock( boolean fair ) {}

	/**
	 * Takes the lock, waiting as long as needed. As in the JDK, an interrupt does not stop the wait;
	 * the thread's interrupt status is set again once the lock is taken.
	 */
	@Override
	public void lock() {
		Thread me = Thread.currentThread();
		boolean interrupted = false;
		synchronized( this ) {
			while( owner != null && owner != me ) {
				try {
					wait();
				} catch( InterruptedException e ) {
					interrupted = true;
				}
			}
			owner = me;
			holds++;
		}
		if( interrupted ) {
			me.interrupt();
		}
	}

	@Override
	public boolean tryLock() {
		Thread me = Thread.currentThread();
		synchronized( this ) {
			if( owner != null && owner != me ) {
				return false;
			}
			owner = me;
			holds++;
			return true;
		}
	}

	/**
	 * Releases one hold of the lock; the lock becomes free when the owner has released all its holds.
	 *
	 * @throws IllegalMonitorStateException if the current thread does not hold the lock
	 */
	@Override
	public void unlock() {
		synchronized( this ) {
			if( owner != Thread.currentThread() ) {
				throw new IllegalMonitorStateException();
			}
			holds--;
			if( holds == 0 ) {
				owner = null;
				notifyAll();
			}
		}
	}

	@Override
	public boolean tryLock( long time, TimeUnit unit )
		throws InterruptedException {
		Thread me = Thread.currentThread();
		long deadline = System.currentTimeMillis() + unit.toMillis( time );
		synchronized( this ) {
			while( owner != null && owner != me ) {
				long left = deadline - System.currentTimeMillis();
				if( left <= 0 ) {
					return false;
				}
				wait( left );
			}
			owner = me;
			holds++;
			return true;
		}
	}

	/**
	 * Returns {@code true} if the current thread holds the lock.
	 *
	 * @return {@code true} if the current thread holds the lock
	 */
	public boolean isHeldByCurrentThread() {
		synchronized( this ) {
			return owner == Thread.currentThread();
		}
	}

	/**
	 * Returns {@code true} if some thread holds the lock.
	 *
	 * @return {@code true} if some thread holds the lock
	 */
	public boolean isLocked() {
		synchronized( this ) {
			return owner != null;
		}
	}

	/*
	 * Releases all the holds of the current thread, for Condition.await, and returns how many there
	 * were.
	 */
	private int releaseAll() {
		synchronized( this ) {
			if( owner != Thread.currentThread() ) {
				throw new IllegalMonitorStateException();
			}
			int saved = holds;
			holds = 0;
			owner = null;
			notifyAll();
			return saved;
		}
	}

	/*
	 * Takes the lock again after Condition.await, with the holds it had before.
	 */
	private void reacquire( int saved ) {
		lock();
		synchronized( this ) {
			holds = saved;
		}
	}

	/**
	 * Creates a condition bound to this lock.
	 *
	 * @return the new condition
	 */
	@Override
	public TCondition newCondition() {
		return new Cond();
	}

	/*
	 * A condition, built on its own monitor. Each signal starts a new generation; a waiting thread
	 * returns when the generation has changed since it started waiting. The generation is read and the
	 * lock released while holding the condition's monitor, which a signalling thread needs too: so a
	 * signal cannot slip in between and be lost.
	 *
	 * The monitors are always taken in the order condition, then lock, never the reverse, so they
	 * cannot deadlock.
	 */
	private class Cond implements TCondition {
		private long generation;

		/**
		 * As in the JDK, the lock is held again when this method returns, also when it throws.
		 */
		@Override
		public void await()
			throws InterruptedException {
			int saved;
			InterruptedException interrupted = null;
			synchronized( this ) {
				long g = generation;
				saved = releaseAll();
				try {
					while( generation == g ) {
						wait();
					}
				} catch( InterruptedException e ) {
					interrupted = e;
				}
			}
			reacquire( saved );
			if( interrupted != null ) {
				throw interrupted;
			}
		}

		/**
		 * As in the JDK, the lock is held again when this method returns, also when it throws. A time of
		 * zero waits for one millisecond, since a wait of zero would mean forever.
		 */
		@Override
		public boolean await( long time, TimeUnit unit )
			throws InterruptedException {
			long deadline = System.currentTimeMillis() + Math.max( 1, unit.toMillis( time ) );
			boolean signalled;
			int saved;
			InterruptedException interrupted = null;
			synchronized( this ) {
				long g = generation;
				saved = releaseAll();
				try {
					long left;
					// A wake-up before the deadline without a signal keeps waiting
					while( generation == g && (left = deadline - System.currentTimeMillis()) > 0 ) {
						wait( left );
					}
				} catch( InterruptedException e ) {
					interrupted = e;
				}
				signalled = generation != g;
			}
			reacquire( saved );
			if( interrupted != null ) {
				throw interrupted;
			}
			return signalled;
		}

		/**
		 * Wakes up all waiting threads, which the Condition contract allows: callers must check their own
		 * state after waking up anyway.
		 */
		@Override
		public void signal() {
			signalAll();
		}

		@Override
		public void signalAll() {
			synchronized( this ) {
				generation++;
				notifyAll();
			}
		}
	}
}
