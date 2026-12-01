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

package org.teavm.classlib.java.util.concurrent.locks;

import java.util.concurrent.locks.Lock;

/**
 * {@code java.util.concurrent.locks.ReadWriteLock}, which TeaVM's class library lacks. Implemented
 * by {@link TReentrantReadWriteLock}.
 *
 * @author Santino Paja
 */
public interface TReadWriteLock {
	/**
	 * Returns the lock for reading.
	 *
	 * @return the lock for reading
	 */
	Lock readLock();

	/**
	 * Returns the lock for writing.
	 *
	 * @return the lock for writing
	 */
	Lock writeLock();
}
