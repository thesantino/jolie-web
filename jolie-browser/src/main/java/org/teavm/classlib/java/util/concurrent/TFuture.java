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

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * {@code java.util.concurrent.Future}, which TeaVM's class library lacks: the result of an
 * asynchronous task. Implemented by {@code jolie.compat.TaskFuture} and {@link TCompletableFuture}.
 *
 * @param <V> the type of the result
 * @author Santino Paja
 */
public interface TFuture< V > {
	/**
	 * Cancels the task, unless it is already done.
	 *
	 * @param mayInterruptIfRunning whether the thread running the task may be interrupted
	 * @return {@code true} if this call cancelled the task
	 */
	boolean cancel( boolean mayInterruptIfRunning );

	/**
	 * Returns {@code true} if the task was cancelled.
	 *
	 * @return {@code true} if the task was cancelled
	 */
	boolean isCancelled();

	/**
	 * Returns {@code true} if the task has ended, in any way.
	 *
	 * @return {@code true} if the task has ended
	 */
	boolean isDone();

	/**
	 * Waits for the task to end.
	 *
	 * @return the result
	 * @throws InterruptedException if the waiting thread is interrupted
	 * @throws ExecutionException if the task failed
	 */
	V get()
		throws InterruptedException, ExecutionException;

	/**
	 * Waits for the task to end, at most for the given time.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return the result
	 * @throws InterruptedException if the waiting thread is interrupted
	 * @throws ExecutionException if the task failed
	 * @throws TimeoutException if the task did not end in time
	 */
	V get( long timeout, TimeUnit unit )
		throws InterruptedException, ExecutionException, TimeoutException;
}
