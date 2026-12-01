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

/**
 * {@code java.util.concurrent.RejectedExecutionException}, which TeaVM's class library lacks:
 * thrown when an executor cannot accept a task, e.g. after it has been shut down (see
 * {@link TThreadPoolExecutor.AbortPolicy}).
 *
 * @author Santino Paja
 */
public class TRejectedExecutionException extends RuntimeException {
	private static final long serialVersionUID = -375805702767069545L;

	/**
	 * Constructor.
	 */
	public TRejectedExecutionException() {
		super();
	}

	/**
	 * Constructor.
	 *
	 * @param message the detail message
	 */
	public TRejectedExecutionException( String message ) {
		super( message );
	}

	/**
	 * Constructor.
	 *
	 * @param message the detail message
	 * @param cause the cause
	 */
	public TRejectedExecutionException( String message, Throwable cause ) {
		super( message, cause );
	}

	/**
	 * Constructor.
	 *
	 * @param cause the cause
	 */
	public TRejectedExecutionException( Throwable cause ) {
		super( cause );
	}
}
