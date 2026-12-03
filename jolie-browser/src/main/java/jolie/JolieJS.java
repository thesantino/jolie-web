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

package jolie;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import jolie.compat.DebugOptions;
import jolie.compat.Diagnostics;
import jolie.compat.FileUrls;
import jolie.compat.JavaServices;
import jolie.compat.Media;
import jolie.compat.Output;
import jolie.compat.Protocols;
import jolie.compat.fs.HttpFileSystem;
import jolie.compat.io.PageOutputStream;
import jolie.compat.io.Stdin;
import jolie.compat.net.VirtualNetwork;
import jolie.compat.proc.ParentProcess;
import jolie.compat.proc.Processes;
import jolie.compat.shim.jolie.cli.CommandLineException;
import jolie.compat.shim.jolie.cli.CommandLineParser;
import jolie.lang.parse.ParserException;
import jolie.lang.parse.Scanner;
import jolie.lang.parse.SemanticVerifier;
import jolie.lang.parse.ast.ServiceNode;
import jolie.lang.parse.module.ModuleParsingConfiguration;
import jolie.lang.parse.module.ModuleSource;
import jolie.lang.parse.module.Modules;
import jolie.runtime.Value;
import jolie.runtime.correlation.CorrelationEngine;
import org.teavm.jso.JSExport;
import org.teavm.runtime.fs.VirtualFileSystemProvider;

/**
 * The JavaScript API of the browser build of the Jolie interpreter. Each Web Worker loads the
 * compiled module (see worker.js) and drives it through the methods exported here: running and
 * stopping programs, providing files and standard input, bridging the virtual network and running
 * diagnostics.
 *
 * All the platform-specific work is delegated to the classes in {@code jolie.compat}; this class
 * only wires them together and builds the interpreter configuration, as the command line interface
 * does on the JVM.
 *
 * @author Santino Paja
 */
public class JolieJS {
	private static final String CHARSET = "UTF-8";

	/*
	 * Root of the Jolie packages directory, served by the web server next to the compiled module. It
	 * plays the role of the "packages" folder of a JVM installation.
	 */
	private static final String[] PACKAGE_PATHS = new String[] { "/packages" };

	/*
	 * The file system of this worker. It is kept in memory and filled on demand from the web server, or
	 * in advance from the persistent browser storage (see fsPreloadFile).
	 */
	private static final HttpFileSystem FILES = new HttpFileSystem();

	/*
	 * Running interpreters, indexed by program name. An entry is removed when its program ends, fails
	 * or is stopped.
	 */
	private static final Map< String, Interpreter > RUNNING = new ConcurrentHashMap<>();

	private static boolean initialized = false;

	/**
	 * Entry point required by TeaVM. It does nothing: the exported methods are the real API.
	 *
	 * @param args ignored
	 */
	public static void main( String[] args ) {}

	/**
	 * Parses and runs a program in a background thread. If a program with the same name is already
	 * running, it is stopped first.
	 *
	 * @param name the name of the program, also used as its file name ({@code /<name>.ol})
	 * @param source the source code of the program
	 * @return a short status message for the caller
	 */
	@JSExport
	public static String start( String name, String source ) {
		init();
		stopProgram( name );
		new Thread( () -> runProgram( name, source ) ).start();
		return "started";
	}

	/**
	 * Sets the working directory of this worker, against which relative paths are resolved (by default
	 * "/"). Called by worker.js before start, when the page gives a directory.
	 *
	 * @param dir the working directory, an absolute path
	 */
	@JSExport
	public static void chdir( String dir ) {
		init();
		FILES.setUserDir( dir );
	}

	/**
	 * Runs a program as a process of another program: the jolie command started by
	 * {@code ProcessBuilder} in the parent's worker (see {@link Processes}). The arguments are those of
	 * the command line interface; standard output and standard error go to the parent instead of the
	 * page, and the exit code, as the command line interface would set it, is reported to the parent
	 * when the program ends.
	 *
	 * @param name the name of the program, used for its messages to the page
	 * @param args the arguments of the jolie command, separated by "\0"
	 * @param dir the working directory of the program, an absolute path
	 * @return a short status message for the caller
	 */
	@JSExport
	public static String exec( String name, String args, String dir ) {
		init();
		System.setOut( new PrintStream( ParentProcess.stream( 1 ), true ) );
		System.setErr( new PrintStream( ParentProcess.stream( 2 ), true ) );
		FILES.setUserDir( dir );
		String[] argv = args.isEmpty() ? new String[ 0 ] : args.split( "\0", -1 );
		new Thread( () -> runCommand( name, argv ) ).start();
		return "started";
	}

	/**
	 * Called by worker.js when a process started by this worker's program sends output.
	 *
	 * @param id the process
	 * @param fd 1 for standard output, 2 for standard error
	 * @param data the bytes, one character per byte
	 */
	@JSExport
	public static void procData( int id, int fd, String data ) {
		Processes.data( id, fd, data );
	}

	/**
	 * Called by worker.js when a process started by this worker's program has ended, after all its
	 * output.
	 *
	 * @param id the process
	 * @param code the exit code
	 */
	@JSExport
	public static void procExit( int id, int code ) {
		Processes.exit( id, code );
	}

	/**
	 * Stops the program running under the given name, if any. The interpreter is asked to exit in a
	 * background thread, so that the caller is not blocked while its sessions terminate.
	 *
	 * @param name the name of the program to stop
	 * @return a short status message for the caller
	 */
	@JSExport
	public static String stopProgram( String name ) {
		Interpreter interpreter = RUNNING.remove( name );
		if( interpreter == null ) {
			return "nothing running";
		}
		new Thread( () -> {
			try {
				interpreter.exit( 1000 );
			} catch( Throwable e ) {
				Output.write( "stop error: " + e + "\n" );
			}
		} ).start();
		return "stopping";
	}

	/**
	 * Stops all the running programs.
	 *
	 * @return a short status message for the caller
	 */
	@JSExport
	public static String stopAll() {
		for( String name : RUNNING.keySet().toArray( new String[ 0 ] ) ) {
			stopProgram( name );
		}
		return "stopping all";
	}

	/**
	 * Parses and semantically verifies a program without running it.
	 *
	 * @param source the source code of the program
	 * @return {@code "OK"} if the program is valid, {@code "ERROR at <stage>: <message>"} otherwise
	 * @throws IOException if the source could not be written to the file system
	 */
	@JSExport
	public static String parse( String source )
		throws IOException {
		init();
		FILES.writeFile( "/main.ol", source.getBytes( StandardCharsets.UTF_8 ) );
		String stage = "configuration";
		try {
			ModuleParsingConfiguration cfg = new ModuleParsingConfiguration(
				CHARSET, new String[ 0 ], PACKAGE_PATHS, JolieJS.class.getClassLoader(),
				new HashMap< String, Scanner.Token >(), false, true );

			stage = "module-source";
			ModuleSource ms = moduleSource( URI.create( "file:///main.ol" ), source,
				ServiceNode.DEFAULT_MAIN_SERVICE_NAME );

			stage = "parseModule";
			Modules.ModuleParsedResult r = Modules.parseModule( cfg, ms );

			stage = "verifier";
			new SemanticVerifier( r.mainProgram(), new HashMap<>( r.symbolTables() ),
				new SemanticVerifier.Configuration( ServiceNode.DEFAULT_MAIN_SERVICE_NAME ) ).validate();
			return "OK";
		} catch( Throwable e ) {
			return "ERROR at " + stage + ": " + describe( e );
		}
	}

	/**
	 * Loads a file from the persistent browser storage into the file system of this worker. worker.js
	 * calls this method for every stored file before a program starts.
	 *
	 * @param path the absolute path of the file
	 * @param binary the content of the file, one character per byte
	 * @throws IOException if the file could not be created
	 */
	@JSExport
	public static void fsPreloadFile( String path, String binary )
		throws IOException {
		FILES.preloadFile( path, binary );
	}

	/**
	 * Loads a directory from the persistent browser storage into the file system of this worker.
	 *
	 * @param path the absolute path of the directory
	 */
	@JSExport
	public static void fsPreloadDirectory( String path ) {
		FILES.preloadDirectory( path );
	}

	/**
	 * Appends text to the standard input of this worker, as read by the {@code readLine} and
	 * {@code registerForInput} operations of the Console service.
	 *
	 * @param text the text to append
	 */
	@JSExport
	public static void stdin( String text ) {
		Stdin.push( text );
	}

	/**
	 * Closes the standard input of this worker.
	 */
	@JSExport
	public static void stdinClose() {
		Stdin.close();
	}

	/**
	 * Enables the bridge between the virtual network of this worker and the network layer of worker.js,
	 * so that ports can be shared with other workers and, through the relay, with other machines.
	 */
	@JSExport
	public static void netEnable() {
		VirtualNetwork.enableBridge();
	}

	/**
	 * Called by worker.js when a listen request has been processed.
	 *
	 * @param id the identifier of the request
	 * @param ok {@code 1} if the port is now listening, {@code 0} otherwise
	 */
	@JSExport
	public static void netListenResult( int id, int ok ) {
		VirtualNetwork.listenResult( id, ok );
	}

	/**
	 * Called by worker.js when a connection request has been processed.
	 *
	 * @param id the identifier of the request
	 * @param handle the handle of the new connection, or {@code 0} if the connection failed
	 */
	@JSExport
	public static void netConnectResult( int id, int handle ) {
		VirtualNetwork.connectResult( id, handle );
	}

	/**
	 * Called by worker.js when a remote peer opens a connection to a port of this worker.
	 *
	 * @param port the local port the connection was opened to
	 * @param handle the handle of the new connection
	 */
	@JSExport
	public static void netIncoming( int port, int handle ) {
		VirtualNetwork.incoming( port, handle );
	}

	/**
	 * Called by worker.js when data arrives on a connection.
	 *
	 * @param handle the handle of the connection
	 * @param data the received bytes, one character per byte
	 */
	@JSExport
	public static void netData( int handle, String data ) {
		VirtualNetwork.data( handle, data );
	}

	/**
	 * Called by worker.js when a connection is closed by the remote peer.
	 *
	 * @param handle the handle of the connection
	 */
	@JSExport
	public static void netClosed( int handle ) {
		VirtualNetwork.closed( handle );
	}

	/**
	 * Runs a self-check of the platform: charsets, resources and reflection on Java services.
	 *
	 * @return the results of the checks, one per line
	 */
	@JSExport
	public static String probe() {
		init();
		return Diagnostics.selfCheck();
	}

	/**
	 * Measures thread start and join and wait and notify timings, writing them to the page output.
	 */
	@JSExport
	public static void probeThreads() {
		Diagnostics.threadTimings();
	}

	/*
	 * One-time setup of the worker: file system, page output, Java services and protocols. Every
	 * exported method that may run Jolie code calls this first.
	 */
	private static synchronized void init() {
		if( initialized ) {
			return;
		}
		initialized = true;
		VirtualFileSystemProvider.setInstance( FILES );
		URL.setURLStreamHandlerFactory( new FileUrls() );

		System.setOut( new PrintStream( new PageOutputStream( "" ), true ) );
		System.setErr( new PrintStream( new PageOutputStream( "[err] " ), true ) );

		/*
		 * Java services of the standard library. TeaVM cannot load classes by name, so each service is
		 * registered here with a constructor reference and looked up by JavaServices when a program embeds
		 * it. All of them are the unmodified upstream classes.
		 */
		JavaServices.register( "joliex.io.ConsoleService", joliex.io.ConsoleService::new );
		JavaServices.register( "joliex.util.StringUtils", joliex.util.StringUtils::new );
		JavaServices.register( "joliex.util.MathService", joliex.util.MathService::new );
		JavaServices.register( "joliex.util.JsonUtilsService", joliex.util.JsonUtilsService::new );
		JavaServices.register( "joliex.lang.RuntimeService", joliex.lang.RuntimeService::new );
		JavaServices.register( "joliex.util.TimeService", joliex.util.TimeService::new );
		JavaServices.register( "joliex.util.Converter", joliex.util.Converter::new );
		JavaServices.register( "joliex.util.HTMLUtils", joliex.util.HTMLUtils::new );
		JavaServices.register( "joliex.util.QueueUtils", joliex.util.QueueUtils::new );
		JavaServices.register( "joliex.util.SemaphoreUtils", joliex.util.SemaphoreUtils::new );
		JavaServices.register( "joliex.util.UriTemplates", joliex.util.UriTemplates::new );
		JavaServices.register( "joliex.util.ZipUtils", joliex.util.ZipUtils::new );
		JavaServices.register( "joliex.util.IniUtils", joliex.util.IniUtils::new );
		JavaServices.register( "joliex.security.MessageDigestService", joliex.security.MessageDigestService::new );
		JavaServices.register( "joliex.security.SecurityUtils", joliex.security.SecurityUtils::new );
		JavaServices.register( "joliex.lang.Values", joliex.lang.Values::new );
		JavaServices.register( "joliex.lang.Vectors", joliex.lang.Vectors::new );
		JavaServices.register( "joliex.lang.reflection.Reflection", joliex.lang.reflection.Reflection::new );
		JavaServices.register( "joliex.meta.MetaJolie", joliex.meta.MetaJolie::new );
		JavaServices.register( "joliex.lang.inspector.Inspector", joliex.lang.inspector.Inspector::new );
		// Processes are Web Workers, and only the jolie command can be run (see jolie.compat.proc)
		JavaServices.register( "joliex.util.ExecService", joliex.util.ExecService::new );
		JavaServices.register( "joliex.monitoring.StandardMonitor", joliex.monitoring.StandardMonitor::new );

		// The FileService constructor declares a checked exception
		JavaServices.register( "joliex.io.FileService", () -> {
			try {
				return new joliex.io.FileService();
			} catch( Exception e ) {
				throw new RuntimeException( "Could not create FileService", e );
			}
		} );

		/*
		 * Services that are not registered: - SchedulerService and MustacheService depend on libraries that
		 * have not been ported (Quartz and mustache.java); - DatabaseService, NetworkService, SMTPService,
		 * XMPPService and SwingService need capabilities that a browser does not offer; - XmlUtils and
		 * WebServicesUtils need a complete XML implementation, while the browser build only provides stubs;
		 * - AstService lives in a separate module (javaServices/ast), which is not part of this build.
		 */

		/*
		 * Communication media besides socket (which CommCore creates itself): local, for services in the
		 * same interpreter, and auto, which reads the actual location from a file.
		 */
		Media.register( "local", jolie.net.LocalCommChannelFactory::new, jolie.net.LocalListenerFactory::new );
		Media.register( "auto", jolie.net.auto.AutoChannelFactory::new, jolie.net.auto.AutoListenerFactory::new );

		Protocols.register( "sodep", jolie.net.SodepProtocolFactory::new );

		// The HttpProtocolFactory constructor declares checked XML exceptions
		Protocols.register( "http", commCore -> {
			try {
				return new jolie.net.HttpProtocolFactory( commCore );
			} catch( javax.xml.parsers.ParserConfigurationException
				| javax.xml.transform.TransformerConfigurationException e ) {
				throw new RuntimeException( "Could not create http protocol factory", e );
			}
		} );
	}

	/*
	 * Body of the thread started by start(). The stage variable tracks how far the program got, so that
	 * an error can be reported with its context.
	 */
	private static void runProgram( String name, String source ) {
		String stage = "source";
		Interpreter interpreter = null;
		try {
			URI uri = URI.create( "file:///" + name + ".ol" );
			Modules.freeCache( uri );
			FILES.writeFile( "/" + name + ".ol", source.getBytes( StandardCharsets.UTF_8 ) );
			ModuleSource ms = moduleSource( uri, source, "Main" );

			stage = "configuration";
			Interpreter.Configuration conf = configuration( ms );

			stage = "interpreter";
			interpreter = new Interpreter( conf, Optional.of( Value.create() ), Optional.empty() );
			RUNNING.put( name, interpreter );

			stage = "run";
			interpreter.run();

			/*
			 * As in the command line interface, run() returning means that the program is over: Jolie.main
			 * calls System.exit at this point, here we exit the interpreter and notify the page instead.
			 */
			stage = "exit";
			interpreter.exit( 100 );
			RUNNING.remove( name, interpreter );
			Output.write( "\n[" + name + " finished]\n" );
			Output.exited( name );
		} catch( Throwable e ) {
			/*
			 * The stack trace goes to standard error (shown with "[err] " on the page) for debugging; the
			 * summary line names the stage that failed. The page is told that the program has ended, as after a
			 * normal end, so that it does not keep showing the program as running.
			 */
			e.printStackTrace();
			Output.write( "[" + name + "] ERROR at " + stage + ": " + describe( e ) + "\n" );
			if( interpreter != null ) {
				RUNNING.remove( name, interpreter );
			}
			Output.exited( name );
		}
	}

	/*
	 * Body of the thread started by exec(): what the command line interface's main method does, with
	 * the same exit codes and messages on standard error (the message of the exception, or its stack
	 * trace with --stackTraces).
	 */
	private static void runCommand( String name, String[] args ) {
		boolean stackTraces = false;
		for( String a : args ) {
			stackTraces |= a.equals( "--stackTraces" );
		}
		int code = 0;
		try {
			CommandLineParser parser = new CommandLineParser( args, JolieJS.class.getClassLoader() );
			Interpreter interpreter =
				new Interpreter( parser.getInterpreterConfiguration(), Optional.of( Value.create() ),
					Optional.empty() );
			RUNNING.put( name, interpreter );
			interpreter.run();
			interpreter.exit( 100 );
			RUNNING.remove( name, interpreter );
		} catch( CommandLineException e ) {
			System.out.println( e.getMessage() );
		} catch( FileNotFoundException e ) {
			printErr( new FileNotFoundException( "File not found " + e.getMessage() ), stackTraces );
			code = 1;
		} catch( IOException e ) {
			printErr( e, stackTraces );
			code = 2;
		} catch( InterpreterException e ) {
			printErr( e.getCause() instanceof ParserException ? e.getCause() : e, stackTraces );
			code = 3;
		} catch( Throwable e ) {
			printErr( e, stackTraces );
			code = 4;
		}
		System.out.flush();
		System.err.flush();
		ParentProcess.exitCode( code );
		Output.exited( name );
	}

	private static void printErr( Throwable e, boolean stackTrace ) {
		if( stackTrace ) {
			e.printStackTrace();
		} else {
			System.err.println( e.getMessage() );
		}
	}

	/*
	 * The equivalent of the configuration that the command line interface builds from its arguments,
	 * with the defaults of a plain "jolie program.ol" invocation.
	 */
	private static Interpreter.Configuration configuration( ModuleSource ms )
		throws IOException {
		return Interpreter.Configuration.create(
			-1, 0,
			CorrelationEngine.Type.SIMPLE,
			new String[ 0 ], new String[ 0 ], new URL[ 0 ],
			ms, CHARSET, new String[ 0 ],
			new HashMap< String, Scanner.Token >(),
			new JolieClassLoader( new URL[ 0 ], JolieJS.class.getClassLoader() ), false, false,
			false, "all", "console", false, DebugOptions.stackTraces(), 5L * 60 * 1000,
			Level.INFO, PACKAGE_PATHS, "Main",
			Optional.empty() );
	}

	private static ModuleSource moduleSource( URI uri, String source, String serviceName ) {
		return ModuleSource.create( uri, new ByteArrayInputStream( source.getBytes( StandardCharsets.UTF_8 ) ),
			serviceName );
	}

	/*
	 * Returns the string representation of an exception, falling back to its class name when toString
	 * itself throws (this happens with exceptions of classes whose initialization failed).
	 */
	private static String describe( Throwable e ) {
		try {
			return String.valueOf( e );
		} catch( Throwable x ) {
			return e.getClass().getName();
		}
	}
}
