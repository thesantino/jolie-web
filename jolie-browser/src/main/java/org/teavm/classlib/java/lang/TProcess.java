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

package org.teavm.classlib.java.lang;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

/**
 * {@code java.lang.Process}, which TeaVM's class library lacks: a running process, with its
 * standard streams and its exit code. As in the JDK the class is abstract; the browser's
 * implementation, a Jolie program in another Web Worker, is nested in {@code TProcessBuilder}.
 *
 * @author Santino Paja
 */
public abstract class TProcess {
	/**
	 * Constructor.
	 */
	public TProcess() {}

	/**
	 * Returns the stream connected to the standard input of the process.
	 *
	 * @return the standard input of the process
	 */
	public abstract OutputStream getOutputStream();

	/**
	 * Returns the stream connected to the standard output of the process.
	 *
	 * @return the standard output of the process
	 */
	public abstract InputStream getInputStream();

	/**
	 * Returns the stream connected to the standard error of the process.
	 *
	 * @return the standard error of the process
	 */
	public abstract InputStream getErrorStream();

	/**
	 * Waits until the process has ended.
	 *
	 * @return the exit code of the process
	 * @throws InterruptedException if the thread is interrupted while waiting
	 */
	public abstract int waitFor()
		throws InterruptedException;

	/**
	 * Waits until the process has ended, or the timeout expires.
	 *
	 * @param timeout the maximum time to wait
	 * @param unit the unit of the timeout
	 * @return {@code true} if the process has ended
	 * @throws InterruptedException if the thread is interrupted while waiting
	 */
	public boolean waitFor( long timeout, TimeUnit unit )
		throws InterruptedException {
		// As in the JDK: poll, with short sleeps, until the process ends or the time is up
		long end = System.currentTimeMillis() + unit.toMillis( timeout );
		while( isAlive() ) {
			long left = end - System.currentTimeMillis();
			if( left <= 0 ) {
				return false;
			}
			Thread.sleep( Math.min( left, 100 ) );
		}
		return true;
	}

	/**
	 * Returns the exit code of the process.
	 *
	 * @return the exit code of the process
	 * @throws IllegalThreadStateException if the process has not ended yet
	 */
	public abstract int exitValue();

	/**
	 * Ends the process.
	 */
	public abstract void destroy();

	/**
	 * Ends the process. In the browser there is no difference with {@link #destroy()}: the worker is
	 * terminated in both cases.
	 *
	 * @return this process
	 */
	public TProcess destroyForcibly() {
		destroy();
		return this;
	}

	/**
	 * Returns {@code true} if the process has not ended yet.
	 *
	 * @return {@code true} if the process is running
	 */
	public boolean isAlive() {
		try {
			exitValue();
			return false;
		} catch( IllegalThreadStateException e ) {
			return true;
		}
	}
}
