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

import java.util.concurrent.LinkedBlockingDeque;

/**
 * {@code java.util.concurrent.SynchronousQueue}, which TeaVM's class library lacks. The interpreter
 * only creates one to pass it to its thread pool's constructor, which ignores it in the browser
 * (see {@link TThreadPoolExecutor}). So it is not a real synchronous queue: it is an ordinary
 * unbounded queue, where offering an element always succeeds instead of waiting for a taker.
 *
 * @param <E> the type of the elements
 * @author Santino Paja
 */
public class TSynchronousQueue< E > extends LinkedBlockingDeque< E > {
	/**
	 * Constructor.
	 */
	public TSynchronousQueue() {
		super();
	}
}
