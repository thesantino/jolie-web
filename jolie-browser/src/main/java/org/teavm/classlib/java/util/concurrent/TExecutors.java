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

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import jolie.compat.SingleThreadScheduler;

/**
 * {@code java.util.concurrent.Executors}, which TeaVM's class library lacks, reduced to the factory
 * methods the interpreter uses. Every scheduled executor is a {@link SingleThreadScheduler}, which
 * {@code jolie.compat.SchedulerCompat} relies on.
 *
 * @author Santino Paja
 */
public final class TExecutors {
	private TExecutors() {}

	/**
	 * Creates a scheduled executor whose threads come from the given factory.
	 *
	 * @param factory creates the threads that run the tasks
	 * @return the new executor
	 */
	public static ScheduledExecutorService newSingleThreadScheduledExecutor( ThreadFactory factory ) {
		/*
		 * The cast goes through Object because javac sees SingleThreadScheduler as a
		 * TScheduledExecutorService, not a ScheduledExecutorService; TeaVM compiles both names to the same
		 * interface.
		 */
		return (ScheduledExecutorService) (Object) new SingleThreadScheduler( factory );
	}

	/**
	 * Creates a scheduled executor with plain threads.
	 *
	 * @return the new executor
	 */
	public static ScheduledExecutorService newSingleThreadScheduledExecutor() {
		return newSingleThreadScheduledExecutor( r -> new Thread( r ) );
	}
}
