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

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * {@code java.util.concurrent.ExecutorService}, which TeaVM's class library lacks, reduced to the
 * methods the compiled code uses.
 *
 * @author Santino Paja
 */
public interface TExecutorService extends Executor {
	/**
	 * Stops accepting tasks; the tasks already submitted still run.
	 */
	void shutdown();

	/**
	 * Stops accepting tasks and tries to stop the running ones.
	 *
	 * @return the tasks that had not started
	 */
	List< Runnable > shutdownNow();

	/**
	 * Returns {@code true} if the executor has been shut down.
	 *
	 * @return {@code true} if the executor has been shut down
	 */
	boolean isShutdown();

	/**
	 * Returns {@code true} if the executor has been shut down and all its tasks have ended.
	 *
	 * @return {@code true} if the executor has terminated
	 */
	boolean isTerminated();

	/**
	 * Waits until the executor has terminated, at most for the given time.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return {@code true} if the executor terminated in time
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	boolean awaitTermination( long timeout, TimeUnit unit )
		throws InterruptedException;

	/**
	 * Submits a task with a result.
	 *
	 * @param task the task
	 * @param <T> the type of the result
	 * @return the future of the result
	 */
	< T > Future< T > submit( Callable< T > task );

	/**
	 * Submits a task.
	 *
	 * @param task the task
	 * @return the future of the task
	 */
	Future< ? > submit( Runnable task );
}
