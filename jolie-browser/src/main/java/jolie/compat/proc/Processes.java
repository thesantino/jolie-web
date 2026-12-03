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

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.teavm.jso.JSBody;

/**
 * Processes in the browser: each one is a Jolie program in its own Web Worker, the closest thing a
 * browser has to an operating system process (its own memory, its own interpreter, its own output,
 * and it can be terminated from outside). {@code ProcessBuilder.start()} comes here.
 *
 * Only the {@code jolie} command can be run (also as jolie.bat, jolie.cmd or a path ending with
 * them): its arguments are those of the command line interface. Any other command fails with the
 * {@link IOException} the JDK throws for a program that does not exist, so a Jolie program sees the
 * browser as a machine where only Jolie is installed.
 *
 * The new worker is created by the page, not by this worker, so that the child program shares the
 * page's virtual network and persistent files like every other program; worker.js asks the page for
 * it (self.jolieSpawn) and connects the child's standard streams and exit code to this worker over
 * a MessageChannel. Their data comes back through {@link #data} and {@link #exit}, called by
 * JolieJS, and goes to the {@link Peer} of the process: the {@code Process} object, which lives in
 * the {@code ProcessBuilder} shim.
 *
 * This class must not name the shim classes ({@code TProcess} and the like) in its signatures:
 * TeaVM renames them to their {@code java.*} names only in its class library, so a method taking or
 * returning them would not be found by the shims' calls.
 *
 * @author Santino Paja
 */
public final class Processes {
	/**
	 * The receiving end of a process: its output and its exit code, as they arrive from its worker.
	 */
	public interface Peer {
		/**
		 * Receives output of the process.
		 *
		 * @param fd 1 for standard output, 2 for standard error
		 * @param data the bytes, one character per byte
		 */
		void output( int fd, String data );

		/**
		 * Receives the end of the process, after all its output.
		 *
		 * @param code the exit code
		 */
		void exited( int code );
	}

	private static final Map< Integer, Peer > LIVE = new ConcurrentHashMap<>();
	private static int nextId = 1;

	private Processes() {}

	/**
	 * Starts a process.
	 *
	 * @param command the program and its arguments
	 * @param directory the working directory, or {@code null} for the one of this worker
	 * @param peer receives the output and the exit code of the process
	 * @return the identifier of the process, for {@link #stdin}, {@link #stdinClose} and {@link #kill}
	 * @throws IOException if the command is not jolie, or the page cannot start workers
	 */
	public static int start( List< String > command, File directory, Peer peer )
		throws IOException {
		String program = command.get( 0 );
		String where = directory == null ? "" : " (in directory \"" + directory + "\")";
		if( !isJolie( program ) ) {
			throw new IOException( "Cannot run program \"" + program + "\"" + where
				+ ": error=2, No such file or directory (only the jolie command can be run in the browser)" );
		}
		String dir = normalize( (directory == null ? new File( "" ) : directory).getAbsolutePath() );

		StringBuilder args = new StringBuilder();
		for( int i = 1; i < command.size(); i++ ) {
			if( i > 1 ) {
				args.append( '\0' );
			}
			args.append( command.get( i ) );
		}

		int id;
		synchronized( Processes.class ) {
			id = nextId++;
		}
		LIVE.put( id, peer );
		if( !spawn( id, args.toString(), dir ) ) {
			LIVE.remove( id );
			throw new IOException( "Cannot run program \"" + program + "\"" + where
				+ ": this worker cannot start other programs" );
		}
		return id;
	}

	/**
	 * Delivers output of a process, as it arrives from its worker.
	 *
	 * @param id the process
	 * @param fd 1 for standard output, 2 for standard error
	 * @param data the bytes, one character per byte
	 */
	public static void data( int id, int fd, String data ) {
		Peer p = LIVE.get( id );
		if( p != null ) {
			p.output( fd, data );
		}
	}

	/**
	 * Records the end of a process. All its output has arrived before.
	 *
	 * @param id the process
	 * @param code its exit code
	 */
	public static void exit( int id, int code ) {
		Peer p = LIVE.remove( id );
		if( p != null ) {
			p.exited( code );
		}
	}

	/* "jolie", "jolie.bat", "/usr/bin/jolie", "C:\\Jolie\\jolie.cmd"... */
	private static boolean isJolie( String program ) {
		String s = program.replace( '\\', '/' );
		String name = s.substring( s.lastIndexOf( '/' ) + 1 ).toLowerCase();
		return name.equals( "jolie" ) || name.equals( "jolie.bat" ) || name.equals( "jolie.cmd" )
			|| name.equals( "jolie.exe" );
	}

	/* Resolves "." and ".." and removes a trailing slash: "/./a/b/../c/" -> "/a/c". */
	static String normalize( String path ) {
		Deque< String > parts = new ArrayDeque<>();
		for( String part : path.replace( '\\', '/' ).split( "/" ) ) {
			if( part.isEmpty() || part.equals( "." ) ) {
				continue;
			}
			if( part.equals( ".." ) ) {
				parts.pollLast();
			} else {
				parts.addLast( part );
			}
		}
		return "/" + String.join( "/", parts );
	}

	/*
	 * Asks worker.js to have the page start the child worker. The arguments are separated by "\0".
	 * Returns false if this worker cannot do it (e.g., a worker that only runs tools).
	 */
	@JSBody( params = { "id", "args", "dir" },
		script = "if (!self.jolieSpawn) return false; self.jolieSpawn(id, args, dir); return true;" )
	private static native boolean spawn( int id, String args, String dir );

	/**
	 * Sends bytes to the standard input of a process.
	 *
	 * @param id the process
	 * @param data the bytes, one character per byte
	 */
	@JSBody( params = { "id", "data" }, script = "if (self.jolieProcStdin) self.jolieProcStdin(id, data);" )
	public static native void stdin( int id, String data );

	/**
	 * Closes the standard input of a process.
	 *
	 * @param id the process
	 */
	@JSBody( params = "id", script = "if (self.jolieProcStdinClose) self.jolieProcStdinClose(id);" )
	public static native void stdinClose( int id );

	/**
	 * Terminates a process; its end comes back through {@link #exit}.
	 *
	 * @param id the process
	 */
	@JSBody( params = "id", script = "if (self.jolieProcKill) self.jolieProcKill(id);" )
	public static native void kill( int id );
}
