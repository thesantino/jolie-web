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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import org.teavm.classlib.java.util.concurrent.TScheduledExecutorService;

/**
 * The browser's replacement of the executor returned by
 * {@code Executors.newSingleThreadScheduledExecutor}, which the interpreter uses for timed tasks
 * (timeouts of requests and of persistent connections, among others).
 *
 * Every task gets its own thread from the factory, which sleeps until the task is due and then runs
 * it. TeaVM's threads are coroutines on the single JavaScript thread of the worker, so a sleeping
 * thread costs little, and only one task runs at any moment. Unlike the JDK executor, however,
 * tasks are not strictly sequential: if a task blocks (e.g., waiting for a message), another task
 * that is due can run in the meantime.
 *
 * Cancelling a task's future wakes its thread at once, so a cancelled timeout does not keep a
 * thread sleeping until its original deadline. As in the JDK, {@link #shutdownNow()} returns the
 * tasks that have not started and were not cancelled; the interpreter runs them itself when it
 * exits.
 *
 * @author Santino Paja
 */
public final class SingleThreadScheduler implements TScheduledExecutorService {
	/*
	 * A scheduled task. The fields are guarded by the lock of the scheduler.
	 */
	private static final class Entry {
		final Runnable task;
		final TaskFuture< Object > future = new TaskFuture<>();
		Thread thread;
		boolean sleeping = true;

		Entry( Runnable task ) {
			this.task = task;
		}
	}

	private final ThreadFactory factory;
	/* Tasks scheduled but not started, and not cancelled. */
	private final List< Entry > pending = new ArrayList<>();
	/* Tasks whose thread has not finished yet (pending, sleeping after a cancellation, or running). */
	private final List< Entry > live = new ArrayList<>();
	private boolean shutdown;

	/**
	 * Constructor.
	 *
	 * @param factory creates the threads that run the tasks
	 */
	public SingleThreadScheduler( ThreadFactory factory ) {
		this.factory = factory;
	}

	/**
	 * Runs a task after a delay.
	 *
	 * @param task the task to run
	 * @param delay the delay
	 * @param unit the unit of the delay
	 * @return the future of the task; cancelled at once if the scheduler is shut down
	 */
	@Override
	public ScheduledFuture< ? > schedule( Runnable task, long delay, TimeUnit unit ) {
		Entry e = new Entry( task );
		long ms = unit.toMillis( delay );
		synchronized( this ) {
			if( shutdown ) {
				e.future.cancel( false );
				return e.future;
			}
			pending.add( e );
			live.add( e );
		}
		Thread t = factory.newThread( () -> run( e, ms ) );
		synchronized( this ) {
			e.thread = t;
		}
		e.future.setThread( t );
		t.start();
		// After start: interrupting a thread that has not started yet would have no effect
		e.future.setOnCancel( () -> wake( e ) );
		return e.future;
	}

	/*
	 * Body of a task's thread: sleep until the task is due, then run it, unless it has been cancelled
	 * or the scheduler has been shut down in the meantime.
	 */
	private void run( Entry e, long ms ) {
		try {
			Thread.sleep( ms );
		} catch( InterruptedException x ) {
			// Woken up by a cancellation or by shutdownNow: the checks below skip the task
		}
		boolean start;
		synchronized( this ) {
			e.sleeping = false;
			start = !shutdown && pending.remove( e );
		}
		/*
		 * The future is checked outside the scheduler's lock, since cancel takes the future's lock and then
		 * the scheduler's: taking them in the opposite order here could deadlock.
		 */
		if( start && !e.future.isDone() ) {
			try {
				e.task.run();
				e.future.complete( null );
			} catch( Throwable x ) {
				e.future.fail( x );
			}
		}
		synchronized( this ) {
			live.remove( e );
			notifyAll();
		}
	}

	/*
	 * Called when a task's future is cancelled: the task will not start, and its thread is woken up if
	 * it is still waiting for the start time.
	 */
	private synchronized void wake( Entry e ) {
		pending.remove( e );
		if( e.sleeping && e.thread != null ) {
			e.thread.interrupt();
		}
	}

	/**
	 * Runs a task as soon as possible.
	 *
	 * @param r the task to run
	 */
	@Override
	public void execute( Runnable r ) {
		schedule( r, 0, TimeUnit.MILLISECONDS );
	}

	/**
	 * Runs a task as soon as possible.
	 *
	 * @param r the task to run
	 * @return the future of the task
	 */
	@Override
	public Future< ? > submit( Runnable r ) {
		return schedule( r, 0, TimeUnit.MILLISECONDS );
	}

	/**
	 * Runs a task with a result as soon as possible. Cancelling the returned future does not prevent
	 * the task from running.
	 *
	 * @param c the task to run
	 * @param <T> the type of the result
	 * @return the future of the result
	 */
	@Override
	public < T > Future< T > submit( Callable< T > c ) {
		TaskFuture< T > f = new TaskFuture<>();
		execute( () -> {
			try {
				f.complete( c.call() );
			} catch( Throwable e ) {
				f.fail( e );
			}
		} );
		return f;
	}

	/**
	 * Stops accepting tasks. Tasks already scheduled still run when they are due.
	 */
	@Override
	public synchronized void shutdown() {
		shutdown = true;
	}

	/**
	 * Stops accepting tasks, cancels every task and interrupts the running ones.
	 *
	 * @return the tasks that had not started and had not been cancelled
	 */
	@Override
	public List< Runnable > shutdownNow() {
		List< Runnable > notStarted = new ArrayList<>();
		List< Entry > all;
		synchronized( this ) {
			shutdown = true;
			for( Entry e : pending ) {
				notStarted.add( e.task );
			}
			pending.clear();
			all = new ArrayList<>( live );
		}
		// Outside the lock: cancelling takes the future's lock, then this one (see run)
		for( Entry e : all ) {
			e.future.cancel( true );
		}
		return notStarted;
	}

	@Override
	public synchronized boolean isShutdown() {
		return shutdown;
	}

	@Override
	public synchronized boolean isTerminated() {
		return shutdown && live.isEmpty();
	}

	/**
	 * Waits until every task's thread has finished.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return {@code true} if all threads have finished, {@code false} if the time ran out
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	@Override
	public synchronized boolean awaitTermination( long timeout, TimeUnit unit )
		throws InterruptedException {
		long deadline = System.currentTimeMillis() + unit.toMillis( timeout );
		while( !live.isEmpty() ) {
			long left = deadline - System.currentTimeMillis();
			if( left <= 0 ) {
				return false;
			}
			wait( left );
		}
		return true;
	}
}
