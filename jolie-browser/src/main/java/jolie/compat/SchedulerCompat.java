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

import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * The targets of the JolieCompatPlugin rules for {@code ScheduledExecutorService}: calls to
 * {@code schedule}, {@code shutdown}, {@code shutdownNow} and {@code awaitTermination} are
 * redirected here, with the executor as the first argument, and forwarded to
 * {@link SingleThreadScheduler}.
 *
 * The cast assumes that every scheduled executor in the browser build is a SingleThreadScheduler,
 * which holds as long as the browser's {@code Executors} creates no other kind: any other
 * implementation reaching these calls would fail with a ClassCastException.
 *
 * @author Santino Paja
 */
public final class SchedulerCompat {
	private SchedulerCompat() {}

	/**
	 * Replaces {@code ScheduledExecutorService.shutdownNow()}.
	 *
	 * @param s the executor of the replaced call
	 * @return the tasks that had not started
	 */
	public static List< Runnable > shutdownNow( Object s ) {
		return ((SingleThreadScheduler) s).shutdownNow();
	}

	/**
	 * Replaces {@code ScheduledExecutorService.shutdown()}.
	 *
	 * @param s the executor of the replaced call
	 */
	public static void shutdown( Object s ) {
		((SingleThreadScheduler) s).shutdown();
	}

	/**
	 * Replaces {@code ScheduledExecutorService.awaitTermination( long, TimeUnit )}.
	 *
	 * @param s the executor of the replaced call
	 * @param t the maximum time to wait
	 * @param u the unit of the time
	 * @return {@code true} if the executor terminated in time
	 * @throws InterruptedException if the waiting thread is interrupted
	 */
	public static boolean awaitTermination( Object s, long t, TimeUnit u )
		throws InterruptedException {
		return ((SingleThreadScheduler) s).awaitTermination( t, u );
	}

	/**
	 * Replaces {@code ScheduledExecutorService.schedule( Runnable, long, TimeUnit )}.
	 *
	 * @param s the executor of the replaced call
	 * @param task the task to run
	 * @param delay the delay
	 * @param unit the unit of the delay
	 * @return the future of the task
	 */
	public static ScheduledFuture< ? > schedule( Object s, Runnable task, long delay, TimeUnit unit ) {
		return ((SingleThreadScheduler) s).schedule( task, delay, unit );
	}
}
