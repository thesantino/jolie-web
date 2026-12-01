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

import java.util.concurrent.ThreadPoolExecutor;

/**
 * {@code java.util.concurrent.RejectedExecutionHandler}, which TeaVM's class library lacks: what a
 * thread pool does with a task it cannot accept.
 *
 * @author Santino Paja
 */
public interface TRejectedExecutionHandler {
	/**
	 * Handles a task the executor cannot accept.
	 *
	 * @param r the rejected task
	 * @param executor the executor that rejected it
	 */
	void rejectedExecution( Runnable r, ThreadPoolExecutor executor );
}
