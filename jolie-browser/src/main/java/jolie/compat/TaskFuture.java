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

import java.util.concurrent.CancellationException;
import java.util.concurrent.Delayed;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * The result of a task run by the browser's executors: a minimal {@code ScheduledFuture} that the
 * executor completes, or fails, when the task ends. Threads waiting in {@link #get()} are suspended
 * with {@code wait()}, which TeaVM supports.
 *
 * The delay methods of {@code ScheduledFuture} are not meaningful here: the scheduler keeps its own
 * timing, and does not order tasks by their futures.
 *
 * @param <V> the type of the result
 * @author Santino Paja
 */
public final class TaskFuture< V > implements ScheduledFuture< V > {
	private boolean done;
	private boolean cancelled;
	private V value;
	private Throwable error;

	/* The thread running the task, interrupted by cancel( true ). */
	private Thread thread;

	/* Run once on cancellation (see setOnCancel). */
	private Runnable onCancel;

	/**
	 * Completes the future with a result, unless it is already done.
	 *
	 * @param v the result of the task
	 * @return {@code true} if this call completed the future
	 */
	public synchronized boolean complete( V v ) {
		if( done ) {
			return false;
		}
		value = v;
		done = true;
		notifyAll();
		return true;
	}

	/**
	 * Completes the future with an error, unless it is already done.
	 *
	 * @param t the exception thrown by the task
	 * @return {@code true} if this call completed the future
	 */
	public synchronized boolean fail( Throwable t ) {
		if( done ) {
			return false;
		}
		error = t;
		done = true;
		notifyAll();
		return true;
	}

	/**
	 * Records the thread running the task, so that {@link #cancel(boolean)} can interrupt it.
	 *
	 * @param t the thread running the task
	 */
	public synchronized void setThread( Thread t ) {
		this.thread = t;
	}

	/**
	 * Sets an action to run when the future is cancelled, e.g. to wake up an executor thread that is
	 * waiting for the task's start time. If the future is already cancelled, the action runs at once.
	 *
	 * @param action the action to run on cancellation
	 */
	public void setOnCancel( Runnable action ) {
		synchronized( this ) {
			if( !cancelled ) {
				onCancel = action;
				return;
			}
		}
		action.run();
	}

	/**
	 * Cancels the task, unless it is already done. As in the JDK, the thread running the task is
	 * interrupted only if {@code mayInterrupt} is {@code true}. The action set with
	 * {@link #setOnCancel} runs in any case, after the lock of this future is released, so that it can
	 * take the executor's lock without holding two locks at once.
	 *
	 * @param mayInterrupt whether the thread running the task may be interrupted
	 * @return {@code true} if this call cancelled the task
	 */
	@Override
	public boolean cancel( boolean mayInterrupt ) {
		Runnable action;
		synchronized( this ) {
			if( done ) {
				return false;
			}
			cancelled = true;
			done = true;
			notifyAll();
			if( mayInterrupt && thread != null ) {
				thread.interrupt();
			}
			action = onCancel;
			onCancel = null;
		}
		if( action != null ) {
			action.run();
		}
		return true;
	}

	@Override
	public synchronized boolean isCancelled() {
		return cancelled;
	}

	@Override
	public synchronized boolean isDone() {
		return done;
	}

	private V result()
		throws ExecutionException {
		if( cancelled ) {
			throw new CancellationException();
		}
		if( error != null ) {
			throw new ExecutionException( error );
		}
		return value;
	}

	/**
	 * Waits for the task to end.
	 *
	 * @return the result of the task
	 * @throws InterruptedException if the waiting thread is interrupted
	 * @throws ExecutionException if the task failed
	 * @throws CancellationException if the task was cancelled
	 */
	@Override
	public synchronized V get()
		throws InterruptedException, ExecutionException {
		while( !done ) {
			wait();
		}
		return result();
	}

	/**
	 * Waits for the task to end, at most for the given time.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return the result of the task
	 * @throws InterruptedException if the waiting thread is interrupted
	 * @throws ExecutionException if the task failed
	 * @throws TimeoutException if the task did not end in time
	 * @throws CancellationException if the task was cancelled
	 */
	@Override
	public synchronized V get( long timeout, TimeUnit unit )
		throws InterruptedException, ExecutionException, TimeoutException {
		long deadline = System.currentTimeMillis() + unit.toMillis( timeout );
		while( !done ) {
			long left = deadline - System.currentTimeMillis();
			if( left <= 0 ) {
				throw new TimeoutException();
			}
			wait( left );
		}
		return result();
	}

	/**
	 * Not meaningful for these futures.
	 *
	 * @param unit the unit of the result
	 * @return always 0
	 */
	@Override
	public long getDelay( TimeUnit unit ) {
		return 0;
	}

	/**
	 * Not meaningful for these futures: all of them compare as equal.
	 *
	 * @param o the other delayed object
	 * @return always 0
	 */
	@Override
	public int compareTo( Delayed o ) {
		return 0;
	}
}
