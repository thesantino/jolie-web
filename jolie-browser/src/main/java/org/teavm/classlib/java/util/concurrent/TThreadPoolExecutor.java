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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import jolie.compat.TaskFuture;

/**
 * {@code java.util.concurrent.ThreadPoolExecutor}, which TeaVM's class library lacks, reduced to
 * what the interpreter's thread pools ({@code JolieThreadPoolExecutor}) use.
 *
 * It does not pool threads: every task runs in a new thread from the factory. TeaVM's threads are
 * coroutines on the single JavaScript thread of the worker, cheap to create, so reusing them would
 * save little. The pool sizes, the keep-alive time and the queue given to the constructor are
 * ignored. As in the JDK, a task submitted after a shutdown is passed to the rejection handler.
 *
 * @author Santino Paja
 */
public class TThreadPoolExecutor implements TExecutorService {
	private final ThreadFactory factory;
	private final RejectedExecutionHandler handler;
	/* The number of tasks started and not yet ended. */
	private int active = 0;
	private boolean shutdown = false;

	/**
	 * Constructor.
	 *
	 * @param core ignored
	 * @param max ignored
	 * @param keepAlive ignored
	 * @param unit ignored
	 * @param queue ignored
	 * @param factory creates the thread of each task
	 * @param handler handles the tasks submitted after a shutdown
	 */
	public TThreadPoolExecutor( int core, int max, long keepAlive, TimeUnit unit,
		BlockingQueue< Runnable > queue, ThreadFactory factory, RejectedExecutionHandler handler ) {
		this.factory = factory;
		this.handler = handler;
	}

	/**
	 * The default rejection policy of the JDK: rejected tasks cause a RejectedExecutionException.
	 */
	public static class AbortPolicy implements RejectedExecutionHandler {
		/**
		 * Constructor.
		 */
		public AbortPolicy() {}

		/**
		 * Rejects the task.
		 *
		 * @param r the rejected task
		 * @param executor the executor that rejected it
		 * @throws RejectedExecutionException always
		 */
		@Override
		public void rejectedExecution( Runnable r, ThreadPoolExecutor executor ) {
			throw new RejectedExecutionException( "Task " + r + " rejected" );
		}
	}

	/**
	 * Runs a task in a new thread, or passes it to the rejection handler after a shutdown.
	 *
	 * @param r the task
	 */
	@Override
	public void execute( Runnable r ) {
		synchronized( this ) {
			if( shutdown ) {
				/*
				 * The handler receives this executor, as in the JDK. The cast goes through Object because javac
				 * sees this class and ThreadPoolExecutor as unrelated; TeaVM compiles both names to this class.
				 */
				handler.rejectedExecution( r, (ThreadPoolExecutor) (Object) this );
				return;
			}
			active++;
		}
		Runnable wrapped = () -> {
			try {
				r.run();
			} finally {
				synchronized( TThreadPoolExecutor.this ) {
					active--;
					TThreadPoolExecutor.this.notifyAll();
				}
			}
		};
		factory.newThread( wrapped ).start();
	}

	/**
	 * Runs a task in a new thread.
	 *
	 * @param task the task
	 * @return the future of the task
	 */
	@Override
	public Future< ? > submit( Runnable task ) {
		TaskFuture< Object > f = new TaskFuture<>();
		execute( () -> {
			try {
				task.run();
				f.complete( null );
			} catch( Throwable e ) {
				f.fail( e );
			}
		} );
		return f;
	}

	/**
	 * Runs a task with a result in a new thread.
	 *
	 * @param task the task
	 * @param <T> the type of the result
	 * @return the future of the result
	 */
	@Override
	public < T > Future< T > submit( Callable< T > task ) {
		TaskFuture< T > f = new TaskFuture<>();
		execute( () -> {
			try {
				f.complete( task.call() );
			} catch( Throwable e ) {
				f.fail( e );
			}
		} );
		return f;
	}

	/**
	 * Stops accepting tasks; the running ones continue.
	 */
	@Override
	public synchronized void shutdown() {
		shutdown = true;
	}

	/**
	 * Stops accepting tasks. Unlike the JDK, the running tasks are not interrupted; there are never
	 * tasks waiting to start, since each one gets its thread at once.
	 *
	 * @return an empty list
	 */
	@Override
	public synchronized List< Runnable > shutdownNow() {
		shutdown = true;
		return new ArrayList<>();
	}

	@Override
	public synchronized boolean isShutdown() {
		return shutdown;
	}

	@Override
	public synchronized boolean isTerminated() {
		return shutdown && active == 0;
	}

	/**
	 * Waits until all the running tasks have ended, at most for the given time.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return {@code true} if all tasks ended in time
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	@Override
	public synchronized boolean awaitTermination( long timeout, TimeUnit unit )
		throws InterruptedException {
		long deadline = System.currentTimeMillis() + unit.toMillis( timeout );
		while( active > 0 ) {
			long left = deadline - System.currentTimeMillis();
			if( left <= 0 ) {
				return false;
			}
			wait( left );
		}
		return true;
	}
}
