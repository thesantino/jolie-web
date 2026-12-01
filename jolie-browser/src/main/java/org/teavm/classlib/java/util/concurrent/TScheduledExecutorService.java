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

import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * {@code java.util.concurrent.ScheduledExecutorService}, which TeaVM's class library lacks, reduced
 * to the method the interpreter uses. Implemented by {@code jolie.compat.SingleThreadScheduler}.
 *
 * @author Santino Paja
 */
public interface TScheduledExecutorService extends TExecutorService {
	/**
	 * Runs a task after a delay.
	 *
	 * @param task the task
	 * @param delay the delay
	 * @param unit the unit of the delay
	 * @return the future of the task
	 */
	ScheduledFuture< ? > schedule( Runnable task, long delay, TimeUnit unit );
}
