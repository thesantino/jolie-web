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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import jolie.compat.net.BytePipe;
import jolie.compat.proc.Processes;

/**
 * {@code java.lang.ProcessBuilder}, which TeaVM's class library lacks. A browser cannot run
 * operating system processes, so a process here is a Web Worker: {@link #start()} hands the command
 * to {@link Processes}, which runs the {@code jolie} command as a Jolie program in a new worker and
 * rejects every other command with the {@link IOException} the JDK gives for a program that does
 * not exist. The class is reduced to what the standard library uses (ExecService): the command, the
 * working directory and start.
 *
 * @author Santino Paja
 */
public final class TProcessBuilder {
	private List< String > command;
	private File directory;

	/**
	 * Constructor.
	 *
	 * @param command the program and its arguments
	 */
	public TProcessBuilder( List< String > command ) {
		if( command == null ) {
			throw new NullPointerException();
		}
		this.command = command;
	}

	/**
	 * Constructor.
	 *
	 * @param command the program and its arguments
	 */
	public TProcessBuilder( String... command ) {
		this.command = new ArrayList<>( Arrays.asList( command ) );
	}

	/**
	 * Returns the command: the program and its arguments.
	 *
	 * @return the command
	 */
	public List< String > command() {
		return command;
	}

	/**
	 * Sets the command.
	 *
	 * @param command the program and its arguments
	 * @return this builder
	 */
	public TProcessBuilder command( List< String > command ) {
		if( command == null ) {
			throw new NullPointerException();
		}
		this.command = command;
		return this;
	}

	/**
	 * Sets the command.
	 *
	 * @param command the program and its arguments
	 * @return this builder
	 */
	public TProcessBuilder command( String... command ) {
		this.command = new ArrayList<>( Arrays.asList( command ) );
		return this;
	}

	/**
	 * Returns the working directory of the processes this builder starts, or {@code null} for the
	 * working directory of the current one.
	 *
	 * @return the working directory, or {@code null}
	 */
	public File directory() {
		return directory;
	}

	/**
	 * Sets the working directory of the processes this builder starts.
	 *
	 * @param directory the working directory, or {@code null} for the working directory of the current
	 *        process
	 * @return this builder
	 */
	public TProcessBuilder directory( File directory ) {
		this.directory = directory;
		return this;
	}

	/**
	 * Starts a process with the command and the working directory of this builder.
	 *
	 * @return the new process
	 * @throws IOException if the command cannot be run: in the browser, every command but jolie
	 */
	public TProcess start()
		throws IOException {
		if( command.isEmpty() ) {
			throw new IndexOutOfBoundsException();
		}
		for( String part : command ) {
			if( part == null ) {
				throw new NullPointerException();
			}
		}
		WorkerProcess p = new WorkerProcess();
		p.id = Processes.start( new ArrayList<>( command ), directory, p );
		return p;
	}

	/*
	 * A process that is a Jolie program in another Web Worker (see Processes). Its standard output and
	 * standard error are pipes filled with the data its worker sends; its standard input sends what is
	 * written to the worker; its exit code arrives after all its output, and closes both pipes. It
	 * lives here, in the shim, so that TeaVM sees it as a java.lang.Process.
	 */
	private static final class WorkerProcess extends TProcess implements Processes.Peer {
		private int id;
		private final BytePipe stdout = new BytePipe();
		private final BytePipe stderr = new BytePipe();
		private final OutputStream stdin;
		private boolean ended;
		private int exitCode;

		WorkerProcess() {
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

		@Override
		public void output( int fd, String data ) {
			byte[] bytes = new byte[ data.length() ];
			for( int i = 0; i < bytes.length; i++ ) {
				bytes[ i ] = (byte) data.charAt( i );
			}
			(fd == 2 ? stderr : stdout).feed( bytes );
		}

		/* The end of the process: readers get the buffered output, then the end of the stream. */
		@Override
		public void exited( int code ) {
			synchronized( this ) {
				ended = true;
				exitCode = code;
				notifyAll();
			}
			stdout.close();
			stderr.close();
		}
	}
}
