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

package jolie.compat.shim.jolie.cli;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import jolie.Interpreter;
import jolie.compat.DebugOptions;
import jolie.JolieClassLoader;
import jolie.lang.parse.Scanner;
import jolie.lang.parse.module.ModuleSource;
import jolie.runtime.correlation.CorrelationEngine;

/**
 * The browser version of {@code jolie.cli.CommandLineParser}. The command line module is not part
 * of the browser build, so BrowserSubstitutionPolicy substitutes this class for it at compile time.
 *
 * It is used by the services that parse other Jolie programs (MetaJolie, Inspector): they build a
 * command line and ask this class for the resulting interpreter configuration. JolieJS.exec uses it
 * too, for the jolie command run as a process (see jolie.compat.proc). Only these arguments are
 * understood:
 * <ul>
 * <li>{@code -i}/{@code --include} and {@code -p}/{@code --packages}, with paths separated by ";"
 * or ":";</li>
 * <li>{@code -s}/{@code --service}, {@code --charset} and {@code --responseTimeout}
 * (milliseconds);</li>
 * <li>{@code --stackTraces}, which makes logged errors include their stack trace;</li>
 * <li>the program file (the first argument that is not an option), looked up as the command line
 * interface does (see locate), and, after it, the program's own arguments.</li>
 * </ul>
 * The other options of the command line interface that take a value (listed in
 * {@code OPTIONS_WITH_VALUE}) are skipped together with their value; options without a value are
 * skipped alone. An option that takes a value but is not in the list would have its value taken for
 * the program file.
 *
 * Paths refer to the worker's file system, and relative ones are resolved against its working
 * directory: "/", or the directory a program was started in as a process (see JolieJS.exec). As the
 * command line interface does, the program's folder is added first to the include paths; the
 * browser's include and package folders ({@code /include}, {@code /packages}) are always added
 * last.
 *
 * @author Santino Paja
 */
public class CommandLineParser implements Closeable {
	private static final String[] OPTIONS_WITH_VALUE = {
		"-i", "--include", "-p", "--packages", "-s", "--service", "--charset", "-l", "-C", "--connlimit",
		"--correlationAlgorithm", "--responseTimeout", "--log", "--cellId", "--traceLevel", "--traceFile", "--params"
	};

	private final Interpreter.Configuration configuration;

	/**
	 * Parses a command line.
	 *
	 * @param args the arguments, as they would be passed to the jolie command
	 * @param parentClassLoader the parent of the class loader of the configuration
	 * @throws CommandLineException if an option lacks its value, or no program file is given
	 * @throws IOException never, declared for compatibility with the original class
	 */
	public CommandLineParser( String[] args, ClassLoader parentClassLoader )
		throws CommandLineException, IOException {
		this( args, parentClassLoader, false );
	}

	/**
	 * Parses a command line.
	 *
	 * @param args the arguments, as they would be passed to the jolie command
	 * @param parentClassLoader the parent of the class loader of the configuration
	 * @param ignoreFile accepted for compatibility with the original class, but not supported: a
	 *        program file is always required
	 * @throws CommandLineException if an option lacks its value, or no program file is given
	 * @throws IOException never, declared for compatibility with the original class
	 */
	public CommandLineParser( String[] args, ClassLoader parentClassLoader, boolean ignoreFile )
		throws CommandLineException, IOException {
		List< String > includes = new ArrayList<>();
		List< String > packages = new ArrayList<>();
		List< String > programArgs = new ArrayList<>();
		String program = null;
		int programIndex = args.length;
		String service = null;
		String charset = "UTF-8";
		boolean stackTraces = false;
		long responseTimeout = 5L * 60 * 1000;

		for( int i = 0; i < args.length; i++ ) {
			String a = args[ i ];
			if( program != null ) {
				programArgs.add( a );
			} else if( takesValue( a ) ) {
				if( ++i >= args.length ) {
					throw new CommandLineException( "Missing value for option " + a );
				}
				String v = args[ i ];
				switch( a ) {
				case "-i":
				case "--include":
					split( v, includes );
					break;
				case "-p":
				case "--packages":
					split( v, packages );
					break;
				case "-s":
				case "--service":
					service = v;
					break;
				case "--charset":
					charset = v;
					break;
				case "--responseTimeout":
					try {
						responseTimeout = Long.parseLong( v );
					} catch( NumberFormatException e ) {
						throw new CommandLineException( "Invalid --responseTimeout value: " + v );
					}
					break;
				default:
					// Not relevant in the browser
					break;
				}
			} else if( a.equals( "--stackTraces" ) ) {
				stackTraces = true;
			} else if( !a.startsWith( "-" ) ) {
				program = a;
				programIndex = i;
			}
		}
		if( program == null ) {
			throw new CommandLineException( "Input file not specified." );
		}

		String path = locate( program, includes );
		int slash = path.lastIndexOf( '/' );
		/*
		 * The folder is computed before the call to add, not in its argument list. The WebAssembly build
		 * gets this wrong otherwise: TeaVM saves the list, already evaluated, around the call to substring
		 * (where a thread switch could happen) with a type the browser rejects.
		 */
		String folder = slash <= 0 ? "/" : path.substring( 0, slash );
		includes.add( 0, folder );
		includes.add( "/include" );
		packages.add( "/packages" );

		/*
		 * The URI is built from its parts, so that characters such as spaces in the path are escaped
		 * instead of making URI.create fail. The empty host gives "file:///path", the same form JolieJS
		 * uses: URIs are compared when modules are cached and looked up.
		 */
		URI uri;
		try {
			uri = new URI( "file", "", path, null );
		} catch( URISyntaxException e ) {
			throw new CommandLineException( "Invalid program path: " + program );
		}

		// As in the original class, the option arguments are those before the program file
		String[] optionArgs = Arrays.copyOfRange( args, 0, programIndex );

		configuration = Interpreter.Configuration.create(
			-1, 0, CorrelationEngine.Type.SIMPLE,
			includes.toArray( new String[ 0 ] ), optionArgs, new URL[ 0 ],
			ModuleSource.create( uri ), charset, programArgs.toArray( new String[ 0 ] ),
			new HashMap< String, Scanner.Token >(),
			new JolieClassLoader( new URL[ 0 ], parentClassLoader ), false, false,
			false, "all", "console", false, stackTraces || DebugOptions.stackTraces(), responseTimeout,
			Level.INFO, packages.toArray( new String[ 0 ] ), service,
			Optional.empty() );
	}

	/**
	 * Returns the interpreter configuration built from the command line.
	 *
	 * @return the interpreter configuration built from the command line
	 */
	public Interpreter.Configuration getInterpreterConfiguration() {
		return configuration;
	}

	/**
	 * Does nothing: this parser holds no resources.
	 */
	@Override
	public void close() {}

	private static boolean takesValue( String option ) {
		for( String o : OPTIONS_WITH_VALUE ) {
			if( o.equals( option ) ) {
				return true;
			}
		}
		return false;
	}

	/*
	 * Finds the program file as the command line interface does: at its path, relative to the working
	 * directory, or else in each include path in order. The legacy embedding relies on this: it passes
	 * the embedding program's folder with -i and the file as written in the program (e.g.
	 * "private/server.ol"), which is relative to that folder, not to the working directory. If the file
	 * is nowhere, its own path is returned, and reading it fails later with FileNotFoundException, as
	 * on the JVM.
	 */
	private static String locate( String program, List< String > includes ) {
		String path = absolute( program );
		if( new File( path ).exists() || program.replace( '\\', '/' ).startsWith( "/" ) ) {
			return path;
		}
		for( String dir : includes ) {
			String candidate = absolute( dir + "/" + program );
			if( new File( candidate ).exists() ) {
				return candidate;
			}
		}
		return path;
	}

	/*
	 * Adds the paths of an -i or -p value, made absolute. Both separators of the command line interface
	 * are accepted (";" on Windows, ":" elsewhere), so a "file:" URI in the value would be split at its
	 * colon: plain paths are expected here.
	 */
	private static void split( String value, List< String > into ) {
		for( String p : value.split( "[;:]" ) ) {
			if( !p.isEmpty() ) {
				into.add( absolute( p ) );
			}
		}
	}

	/*
	 * Makes a path absolute and normal in the worker's file system: backslashes become slashes, a
	 * "file:" URI becomes its path, a relative path is resolved against the working directory of the
	 * file system, and "." and ".." segments are resolved. (URI.normalize would do the last step, but
	 * it also drops the empty host of "file:///".)
	 */
	private static String absolute( String p ) {
		String s = p.replace( '\\', '/' );
		if( s.startsWith( "file:" ) ) {
			s = URI.create( s ).getPath();
		}
		if( !s.startsWith( "/" ) ) {
			s = new File( s ).getAbsolutePath().replace( '\\', '/' );
		}
		Deque< String > parts = new ArrayDeque<>();
		for( String part : s.split( "/" ) ) {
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
}
