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

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import jolie.compat.TaskFuture;

/**
 * {@code java.util.concurrent.CompletableFuture}, which TeaVM's class library lacks, reduced to the
 * methods the interpreter uses: a future completed explicitly, e.g. by the thread that starts an
 * interpreter, and waited on by others. The waiting and the result are delegated to a
 * {@link TaskFuture}. The composition methods (thenApply and the like) are not provided.
 *
 * @param <T> the type of the result
 * @author Santino Paja
 */
public class TCompletableFuture< T > implements Future< T > {
	private final TaskFuture< T > inner = new TaskFuture<>();

	/**
	 * Creates an incomplete future.
	 */
	public TCompletableFuture() {}

	/**
	 * Completes the future with a value, unless it is already done.
	 *
	 * @param value the value
	 * @return {@code true} if this call completed the future
	 */
	public boolean complete( T value ) {
		return inner.complete( value );
	}

	/**
	 * Completes the future with an exception, unless it is already done.
	 *
	 * @param t the exception
	 * @return {@code true} if this call completed the future
	 */
	public boolean completeExceptionally( Throwable t ) {
		return inner.fail( t );
	}

	/**
	 * Waits for the result, as the JDK method does: interrupts do not stop the wait (the interrupt
	 * status is set again afterwards), and a failure is thrown unchecked.
	 *
	 * @return the result
	 * @throws CompletionException if the future completed exceptionally, with the exception as cause
	 * @throws CancellationException if the future was cancelled
	 */
	public T join() {
		boolean interrupted = false;
		try {
			while( true ) {
				try {
					return inner.get();
				} catch( InterruptedException e ) {
					interrupted = true;
				} catch( ExecutionException e ) {
					throw new CompletionException( e.getCause() );
				}
			}
		} finally {
			if( interrupted ) {
				Thread.currentThread().interrupt();
			}
		}
	}

	/**
	 * Returns the result if the future is done, otherwise the given value.
	 *
	 * @param valueIfAbsent the value to return if the future is not done
	 * @return the result, or {@code valueIfAbsent}
	 * @throws CompletionException if the future completed exceptionally
	 * @throws CancellationException if the future was cancelled
	 */
	public T getNow( T valueIfAbsent ) {
		return inner.isDone() ? join() : valueIfAbsent;
	}

	@Override
	public boolean cancel( boolean mayInterruptIfRunning ) {
		return inner.cancel( mayInterruptIfRunning );
	}

	@Override
	public boolean isCancelled() {
		return inner.isCancelled();
	}

	@Override
	public boolean isDone() {
		return inner.isDone();
	}

	@Override
	public T get()
		throws InterruptedException, ExecutionException {
		return inner.get();
	}

	@Override
	public T get( long timeout, TimeUnit unit )
		throws InterruptedException, ExecutionException, TimeoutException {
		return inner.get( timeout, unit );
	}

	/**
	 * Returns a future already completed with the value.
	 *
	 * @param value the value
	 * @param <U> the type of the value
	 * @return the completed future
	 */
	@SuppressWarnings( "unchecked" )
	public static < U > CompletableFuture< U > completedFuture( U value ) {
		TCompletableFuture< U > f = new TCompletableFuture<>();
		f.complete( value );
		// Through Object: javac sees TCompletableFuture, TeaVM compiles both names to the same class
		return (CompletableFuture< U >) (Object) f;
	}
}
