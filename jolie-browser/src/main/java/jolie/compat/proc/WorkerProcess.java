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

package jolie.compat.proc;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import jolie.compat.net.BytePipe;
import org.teavm.classlib.java.lang.TProcess;

/**
 * A process that is a Jolie program in another Web Worker (see {@link Processes}). Its standard
 * output and standard error are pipes filled with the data its worker sends; its standard input
 * sends what is written to the worker; its exit code arrives after all its output, and closes both
 * pipes.
 *
 * @author Santino Paja
 */
final class WorkerProcess extends TProcess {
	private final int id;
	private final BytePipe stdout = new BytePipe();
	private final BytePipe stderr = new BytePipe();
	private final OutputStream stdin;
	private boolean ended;
	private int exitCode;

	WorkerProcess( int id ) {
		this.id = id;
		this.stdin = new OutputStream() {
			private boolean closed;

			@Override
			public void write( int b )
				throws IOException {
				write( new byte[] { (byte) b }, 0, 1 );
			}

			@Override
			public void write( byte[] b, int off, int len )
				throws IOException {
				if( closed ) {
					throw new IOException( "Stream closed" );
				}
				char[] chars = new char[ len ];
				for( int i = 0; i < len; i++ ) {
					chars[ i ] = (char) (b[ off + i ] & 0xff);
				}
				Processes.stdin( WorkerProcess.this.id, new String( chars ) );
			}

			@Override
			public void close() {
				if( !closed ) {
					closed = true;
					Processes.stdinClose( WorkerProcess.this.id );
				}
			}
		};
	}

	@Override
	public OutputStream getOutputStream() {
		return stdin;
	}

	@Override
	public InputStream getInputStream() {
		return stdout.in;
	}

	@Override
	public InputStream getErrorStream() {
		return stderr.in;
	}

	@Override
	public synchronized int waitFor()
		throws InterruptedException {
		while( !ended ) {
			wait();
		}
		return exitCode;
	}

	@Override
	public synchronized int exitValue() {
		if( !ended ) {
			throw new IllegalThreadStateException( "process hasn't exited" );
		}
		return exitCode;
	}

	@Override
	public void destroy() {
		boolean running;
		synchronized( this ) {
			running = !ended;
		}
		if( running ) {
			Processes.kill( id );
		}
	}

	/* Output from the worker: bytes, one character per byte. */
	void output( int fd, String data ) {
		byte[] bytes = new byte[ data.length() ];
		for( int i = 0; i < bytes.length; i++ ) {
			bytes[ i ] = (byte) data.charAt( i );
		}
		(fd == 2 ? stderr : stdout).feed( bytes );
	}

	/* The end of the process: readers get the buffered output, then the end of the stream. */
	void exited( int code ) {
		synchronized( this ) {
			ended = true;
			exitCode = code;
			notifyAll();
		}
		stdout.close();
		stderr.close();
	}
}
