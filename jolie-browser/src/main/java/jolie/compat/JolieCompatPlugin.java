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

package jolie.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.Instruction;
import org.teavm.model.MethodHolder;
import org.teavm.model.MethodReference;
import org.teavm.model.Program;
import org.teavm.model.ValueType;
import org.teavm.model.Variable;
import org.teavm.model.instructions.BinaryInstruction;
import org.teavm.model.instructions.BinaryOperation;
import org.teavm.model.instructions.ConstructInstruction;
import org.teavm.model.instructions.GetFieldInstruction;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.model.instructions.NullConstantInstruction;
import org.teavm.model.instructions.NumericOperandType;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

/**
 * A TeaVM plugin that adapts the upstream Jolie interpreter, and the libraries it uses, to the
 * browser at compile time, without modifying their sources.
 *
 * TeaVM compiles Java bytecode to JavaScript, but its class library does not cover the whole JDK,
 * and some of the APIs it does cover make no sense in a Web Worker (threads groups, selectors,
 * standard input, class loading by name). This plugin rewrites the bytecode of every class before
 * it is compiled, so that:
 * <ul>
 * <li>calls to such APIs are redirected to static replacements in {@code jolie.compat};</li>
 * <li>the construction of a few classes is redirected to a browser implementation, or dropped;</li>
 * <li>a few methods that cannot work in the browser are removed;</li>
 * <li>integer divisions in the interpreter's classes check for a zero divisor, as on the JVM.</li>
 * </ul>
 *
 * Every rewrite of a method call is one rule in the table of {@link Rewriter}. The plugin is
 * registered through {@code META-INF/services/org.teavm.vm.spi.TeaVMPlugin}.
 *
 * @author Santino Paja
 */
public class JolieCompatPlugin implements TeaVMPlugin {
	/**
	 * Installs the bytecode transformer of this plugin.
	 *
	 * @param host the TeaVM instance compiling the program
	 */
	@Override
	public void install( TeaVMHost host ) {
		host.add( new Rewriter() );
	}

	/**
	 * The bytecode transformer. For every method of every class, it visits each instruction and applies
	 * the first rule that matches it.
	 *
	 * Rules for method calls are kept in a single table, {@code invokeRules}, which is the place to
	 * look when checking how a JDK API is handled. Rules for constructions and field reads are few, so
	 * they are written directly in {@link #rewriteConstruct} and {@link #rewriteGetField}.
	 */
	static final class Rewriter implements ClassHolderTransformer {
		private static final String COMPAT = "jolie.compat.";
		private static final int ANY_ARGS = -1;

		private static final String RESOURCES = COMPAT + "Resources";
		private static final String SCHEDULER = COMPAT + "SchedulerCompat";
		private static final String STDIN = COMPAT + "io.Stdin";
		private static final String CONSOLE_SERVICE = "joliex.io.ConsoleService";
		private static final String CONSOLE_INPUT_THREAD = "joliex.io.ConsoleService$ConsoleInputThread";
		private static final String EXEC_SERVICE = "joliex.util.ExecService";
		private static final String LOCAL_COMM_CHANNEL = "jolie.net.LocalCommChannel";
		private static final String LOCAL_CHANNEL_REFERENCE = COMPAT + "LocalChannelReference";
		private static final String EXEC_GOBBLER = "joliex.util.ExecService$StreamGobbler";
		private static final String SELECTOR_THREAD = "jolie.net.CommCore$SelectorThread";

		private static ValueType obj( String className ) {
			return ValueType.object( className );
		}

		/*
		 * Builds a method reference. As in the JVM descriptors, the last type of the signature is the
		 * return type.
		 */
		private static MethodReference ref( String className, String name, ValueType... signature ) {
			return new MethodReference( className, name, signature );
		}

		private static final ValueType OBJECT = obj( "java.lang.Object" );
		private static final ValueType STRING = obj( "java.lang.String" );
		private static final ValueType CLASS_LOADER = obj( "java.lang.ClassLoader" );

		/*
		 * Replacement methods. An instance method that becomes static takes its former receiver as the
		 * first parameter (see toStatic), so, e.g., Logger.setLevel( Level ) is replaced by
		 * LoggerCompat.setLevel( Logger, Level ). The receiver type is Object when the replacement must
		 * accept several unrelated classes.
		 */

		// Resources and files
		private static final MethodReference GET_RESOURCE =
			ref( RESOURCES, "getResource", CLASS_LOADER, STRING, obj( "java.net.URL" ) );
		private static final MethodReference GET_RESOURCE_AS_STREAM =
			ref( RESOURCES, "getResourceAsStream", CLASS_LOADER, STRING, obj( "java.io.InputStream" ) );
		private static final MethodReference CL_GET_RESOURCES =
			ref( RESOURCES, "getResources", CLASS_LOADER, STRING, obj( "java.util.Enumeration" ) );
		private static final MethodReference CL_GET_SYSTEM_RESOURCES =
			ref( RESOURCES, "getSystemResources", STRING, obj( "java.util.Enumeration" ) );
		private static final MethodReference PATHS_GET =
			ref( COMPAT + "PathsCompat", "get", obj( "java.net.URI" ), obj( "java.nio.file.Path" ) );
		private static final MethodReference PATH_TO_URI =
			ref( COMPAT + "PathsCompat", "toUri", obj( "java.nio.file.Path" ), obj( "java.net.URI" ) );
		private static final MethodReference FILES_NEW_INPUT_STREAM =
			ref( COMPAT + "FilesCompat", "newInputStream", obj( "java.nio.file.Path" ),
				ValueType.arrayOf( obj( "java.nio.file.OpenOption" ) ), obj( "java.io.InputStream" ) );

		// System, runtime, logging and locale
		private static final MethodReference SYSTEM_GET_PROPERTY =
			ref( COMPAT + "SystemCompat", "getProperty", STRING, STRING );
		private static final MethodReference RUNTIME_PROCESSORS =
			ref( COMPAT + "RuntimeCompat", "availableProcessors", obj( "java.lang.Runtime" ), ValueType.INTEGER );
		private static final MethodReference RUNTIME_HALT =
			ref( COMPAT + "RuntimeCompat", "halt", obj( "java.lang.Runtime" ), ValueType.INTEGER, ValueType.VOID );
		private static final MethodReference LOGGER_SET_LEVEL =
			ref( COMPAT + "LoggerCompat", "setLevel", obj( "java.util.logging.Logger" ),
				obj( "java.util.logging.Level" ), ValueType.VOID );
		private static final MethodReference LOGGER_IS_LOGGABLE =
			ref( COMPAT + "LoggerCompat", "isLoggable", obj( "java.util.logging.Logger" ),
				obj( "java.util.logging.Level" ), ValueType.BOOLEAN );
		private static final MethodReference LOGGER_LOG_RECORD =
			ref( COMPAT + "LoggerCompat", "log", obj( "java.util.logging.Logger" ),
				obj( "java.util.logging.LogRecord" ), ValueType.VOID );
		private static final MethodReference LOCALE_FOR_TAG =
			ref( COMPAT + "LocaleCompat", "forLanguageTag", STRING, obj( "java.util.Locale" ) );

		// Threads and class loaders
		private static final MethodReference THREAD_INIT_NAME =
			ref( "java.lang.Thread", "<init>", STRING, ValueType.VOID );
		private static final MethodReference THREAD_SET_CL =
			ref( COMPAT + "ThreadCompat", "setContextClassLoader", obj( "java.lang.Thread" ), CLASS_LOADER,
				ValueType.VOID );
		private static final MethodReference THREAD_START =
			ref( COMPAT + "ThreadCompat", "start", obj( "java.lang.Thread" ), ValueType.VOID );
		private static final MethodReference THREAD_IS_ALIVE =
			ref( COMPAT + "ThreadCompat", "isAlive", obj( "java.lang.Thread" ), ValueType.BOOLEAN );
		private static final MethodReference THREAD_JOIN =
			ref( COMPAT + "ThreadCompat", "join", obj( "java.lang.Thread" ), ValueType.VOID );
		private static final MethodReference THREAD_IS_KILLED =
			ref( COMPAT + "ThreadCompat", "isKilled", obj( "jolie.ExecutionThread" ), ValueType.BOOLEAN );
		private static final MethodReference CL_FIND_LOADED =
			ref( COMPAT + "ClassLoaderCompat", "findLoadedClass", CLASS_LOADER, STRING, obj( "java.lang.Class" ) );
		private static final MethodReference CL_GET_PARENT =
			ref( COMPAT + "ClassLoaderCompat", "getParent", CLASS_LOADER, CLASS_LOADER );
		private static final MethodReference CL_FIND_RESOURCE =
			ref( COMPAT + "ClassLoaderCompat", "findResource", CLASS_LOADER, STRING, obj( "java.net.URL" ) );
		private static final MethodReference CL_ADD_URL =
			ref( COMPAT + "ClassLoaderCompat", "addURL", CLASS_LOADER, obj( "java.net.URL" ), ValueType.VOID );
		private static final MethodReference CL_LOAD_CLASS =
			ref( COMPAT + "ClassLoaderCompat", "loadClass", CLASS_LOADER, STRING, obj( "java.lang.Class" ) );

		// Scheduled executor of the interpreter
		private static final MethodReference SCHED_SHUTDOWN_NOW =
			ref( SCHEDULER, "shutdownNow", OBJECT, obj( "java.util.List" ) );
		private static final MethodReference SCHED_SHUTDOWN =
			ref( SCHEDULER, "shutdown", OBJECT, ValueType.VOID );
		private static final MethodReference SCHED_AWAIT =
			ref( SCHEDULER, "awaitTermination", OBJECT, ValueType.LONG, obj( "java.util.concurrent.TimeUnit" ),
				ValueType.BOOLEAN );
		private static final MethodReference SCHED_SCHEDULE =
			ref( SCHEDULER, "schedule", OBJECT, obj( "java.lang.Runnable" ), ValueType.LONG,
				obj( "java.util.concurrent.TimeUnit" ), obj( "java.util.concurrent.ScheduledFuture" ) );

		// Jolie Java services, embedding and protocols
		private static final MethodReference JAVA_SERVICE_CREATE =
			ref( COMPAT + "JavaServices", "create", OBJECT, STRING, obj( "jolie.runtime.JavaService" ) );
		private static final MethodReference EMBEDDING_FACTORY =
			ref( COMPAT + "Embedding", "factory", obj( "jolie.Interpreter" ), STRING,
				obj( "jolie.runtime.embedding.EmbeddedServiceLoaderFactory" ) );
		private static final MethodReference PROTOCOL_FACTORY =
			ref( COMPAT + "Protocols", "create", OBJECT, STRING, obj( "jolie.net.CommCore" ),
				obj( "jolie.net.ext.CommProtocolFactory" ) );
		private static final MethodReference MEDIUM_CHANNEL_FACTORY =
			ref( COMPAT + "Media", "createChannelFactory", OBJECT, STRING, obj( "jolie.net.CommCore" ),
				obj( "jolie.net.ext.CommChannelFactory" ) );
		private static final MethodReference MEDIUM_LISTENER_FACTORY =
			ref( COMPAT + "Media", "createListenerFactory", OBJECT, STRING, obj( "jolie.net.CommCore" ),
				obj( "jolie.net.ext.CommListenerFactory" ) );

		// JDK methods that TeaVM lacks or implements incorrectly
		private static final MethodReference CHARSET_FOR_NAME =
			ref( COMPAT + "JdkCompat", "charsetForName", STRING, obj( "java.nio.charset.Charset" ) );
		private static final MethodReference MAP_COMPUTE_IF_PRESENT =
			ref( COMPAT + "JdkCompat", "mapComputeIfPresent", obj( "java.util.Map" ), OBJECT,
				obj( "java.util.function.BiFunction" ), OBJECT );
		private static final MethodReference CHECK_INT_DIVISOR =
			ref( COMPAT + "JdkCompat", "checkDivisor", ValueType.INTEGER, ValueType.VOID );
		private static final MethodReference CHECK_LONG_DIVISOR =
			ref( COMPAT + "JdkCompat", "checkDivisor", ValueType.LONG, ValueType.VOID );
		private static final MethodReference CHARSET_IS_SUPPORTED =
			ref( COMPAT + "JdkCompat", "charsetIsSupported", STRING, ValueType.BOOLEAN );
		private static final MethodReference CHARSET_TO_STRING =
			ref( COMPAT + "JdkCompat", "charsetToString", obj( "java.nio.charset.Charset" ), STRING );
		private static final MethodReference UNMODIFIABLE_SORTED_SET =
			ref( COMPAT + "JdkCompat", "unmodifiableSortedSet", obj( "java.util.SortedSet" ),
				obj( "java.util.SortedSet" ) );
		private static final MethodReference FILE_TO_PATH =
			ref( COMPAT + "JdkCompat", "fileToPath", obj( "java.io.File" ), obj( "java.nio.file.Path" ) );
		private static final MethodReference CLASS_GET_RESOURCE =
			ref( COMPAT + "JdkCompat", "classGetResource", obj( "java.lang.Class" ), STRING, obj( "java.net.URL" ) );

		// Standard input of the Console service
		private static final MethodReference STDIN_STREAM =
			ref( STDIN, "newInputStream", OBJECT, obj( "java.io.InputStream" ) );
		private static final MethodReference CONSOLE_READ_LINE =
			ref( STDIN, "consoleReadLine", OBJECT, STRING );
		private static final MethodReference CONSOLE_READ_PASSWORD =
			ref( STDIN, "consoleReadPassword", OBJECT, ValueType.arrayOf( ValueType.CHARACTER ) );

		// Reflection
		private static final MethodReference METHOD_INVOKE =
			ref( COMPAT + "ReflectCompat", "invoke", obj( "java.lang.reflect.Method" ), OBJECT,
				ValueType.arrayOf( OBJECT ), OBJECT );

		/*
		 * Classes whose construction is redirected to a browser implementation with the same constructors.
		 * Both the "new" instruction and the constructor call are rewritten (see rewriteConstruct and
		 * redirectedConstructor).
		 */
		private static final Map< String, String > NEW_TYPE = Map.of(
			"jolie.net.SocketListenerFactory", "jolie.net.BrowserListenerFactory",
			"jolie.net.SocketCommChannelFactory", "jolie.net.BrowserChannelFactory" );

		/*
		 * Methods removed from upstream classes because they cannot work in the browser. Removing them also
		 * keeps their dependencies out of the compiled output: validateJson needs a JSON schema library,
		 * stats needs the JVM management API.
		 */
		private static final Map< String, Set< String > > REMOVE = Map.of(
			"joliex.util.JsonUtilsService", Set.of( "validateJson" ),
			"joliex.lang.RuntimeService", Set.of( "stats" ) );

		/*
		 * The name of the class being transformed, for the rules that only apply inside (or outside) a
		 * given class.
		 */
		private String current = "";

		/*
		 * The rules for method calls. Each rule checks whether it matches an invocation and, if so,
		 * rewrites it and returns true. Rules are tried in order and the first match wins, so a rule
		 * restricted with in() or notIn() must come before any more general rule for the same method.
		 */
		private final List< Predicate< InvokeInstruction > > invokeRules = List.of(
			// Resources and files. Resources itself calls the real ClassLoader methods as a fallback.
			this::pathsGetUri,
			retarget( "java.nio.file.Files", "newInputStream", 2, FILES_NEW_INPUT_STREAM ),
			toStatic( "java.nio.file.Path", "toUri", 0, PATH_TO_URI ),
			notIn( RESOURCES, toStatic( "java.lang.ClassLoader", "getResource", 1, GET_RESOURCE ) ),
			notIn( RESOURCES, toStatic( "java.lang.ClassLoader", "getResourceAsStream", 1, GET_RESOURCE_AS_STREAM ) ),
			notIn( RESOURCES, toStatic( "java.lang.ClassLoader", "getResources", 1, CL_GET_RESOURCES ) ),
			retarget( "java.lang.ClassLoader", "getSystemResources", 1, CL_GET_SYSTEM_RESOURCES ),

			// System, runtime, logging and locale. SystemCompat and LoggerCompat call the real methods.
			notIn( COMPAT + "SystemCompat", retarget( "java.lang.System", "getProperty", 1, SYSTEM_GET_PROPERTY ) ),
			toStatic( "java.lang.Runtime", "availableProcessors", 0, RUNTIME_PROCESSORS ),
			toStatic( "java.lang.Runtime", "halt", 1, RUNTIME_HALT ),
			toStatic( "java.util.logging.Logger", "setLevel", 1, LOGGER_SET_LEVEL ),
			toStatic( "java.util.logging.Logger", "isLoggable", 1, LOGGER_IS_LOGGABLE ),
			notIn( COMPAT + "LoggerCompat", toStatic( "java.util.logging.Logger", "log", 1, LOGGER_LOG_RECORD ) ),
			retarget( "java.util.Locale", "forLanguageTag", 1, LOCALE_FOR_TAG ),

			// Threads and class loaders. setContextClassLoader matches any owner: Thread and its subclasses,
			// such as JolieExecutorThread.
			this::threadWithoutGroup,
			toStatic( null, "setContextClassLoader", 1, THREAD_SET_CL ),
			// ExecService checks and joins its StreamGobbler even when it never started it, and in TeaVM a
			// thread counts as alive from its creation (see ThreadCompat.start)
			in( EXEC_SERVICE, toStatic( EXEC_GOBBLER, "start", 0, THREAD_START ) ),
			in( EXEC_SERVICE, toStatic( EXEC_GOBBLER, "isAlive", 0, THREAD_IS_ALIVE ) ),
			in( EXEC_SERVICE, toStatic( EXEC_GOBBLER, "join", 0, THREAD_JOIN ) ),
			// Loops of Jolie programs give other threads a chance to run (see ThreadCompat.isKilled).
			// Only ExecutionThread and its subclasses define isKilled.
			notIn( COMPAT + "ThreadCompat", toStatic( null, "isKilled", 0, THREAD_IS_KILLED ) ),
			toStatic( "jolie.JolieClassLoader", "findLoadedClass", ANY_ARGS, CL_FIND_LOADED ),
			toStatic( "jolie.JolieClassLoader", "getParent", ANY_ARGS, CL_GET_PARENT ),
			toStatic( "jolie.JolieClassLoader", "findResource", ANY_ARGS, CL_FIND_RESOURCE ),
			toStatic( "jolie.JolieClassLoader", "addURL", ANY_ARGS, CL_ADD_URL ),
			toStatic( "java.lang.ClassLoader", "loadClass", 1, CL_LOAD_CLASS ),

			// Reflection. Method.invoke as in the JDK: exceptions of the invoked method are wrapped in
			// InvocationTargetException, which JavaService turns into fault responses. ReflectCompat calls
			// the real Method.invoke.
			notIn( COMPAT + "ReflectCompat", toStatic( "java.lang.reflect.Method", "invoke", 2, METHOD_INVOKE ) ),

			// Scheduled executor of the interpreter
			toStatic( "java.util.concurrent.ScheduledExecutorService", "shutdownNow", 0, SCHED_SHUTDOWN_NOW ),
			toStatic( "java.util.concurrent.ScheduledExecutorService", "shutdown", 0, SCHED_SHUTDOWN ),
			toStatic( "java.util.concurrent.ScheduledExecutorService", "awaitTermination", 2, SCHED_AWAIT ),
			toStatic( "java.util.concurrent.ScheduledExecutorService", "schedule", 3, SCHED_SCHEDULE ),

			// Jolie Java services, embedding, protocols, media and networking. CommCore never gets a selector
			// thread, since sockets are replaced by the virtual network: its construction is replaced by
			// null in rewriteConstruct, and the calls on it are dropped.
			toStatic( "jolie.runtime.embedding.JavaServiceNodeLoader", "loadJavaClass", 1, JAVA_SERVICE_CREATE ),
			toStatic( "jolie.Interpreter", "getEmbeddedServiceLoaderFactory", 1, EMBEDDING_FACTORY ),
			toStatic( "jolie.JolieClassLoader", "createCommProtocolFactory", 2, PROTOCOL_FACTORY ),
			toStatic( "jolie.JolieClassLoader", "createCommChannelFactory", 2, MEDIUM_CHANNEL_FACTORY ),
			toStatic( "jolie.JolieClassLoader", "createCommListenerFactory", 2, MEDIUM_LISTENER_FACTORY ),
			this::redirectedConstructor,
			// The weak reference of a local channel to the interpreter it sends to, for diagnostics (see
			// LocalChannelReference). The "new" instruction is rewritten in rewriteConstruct.
			in( LOCAL_COMM_CHANNEL, this::localChannelReference ),
			delete( SELECTOR_THREAD, "<init>" ),
			delete( "java.nio.channels.Selector", "wakeup" ),

			// JDK methods that TeaVM lacks or implements incorrectly. Charset.forName is redirected also in
			// TeaVM's own classes (String), so that charset aliases work everywhere; JdkCompat calls the
			// real one.
			notIn( COMPAT + "JdkCompat", retarget( "java.nio.charset.Charset", "forName", 1, CHARSET_FOR_NAME ) ),
			retarget( "java.nio.charset.Charset", "isSupported", 1, CHARSET_IS_SUPPORTED ),
			// computeIfPresent matches any owner (Map, ConcurrentMap, ConcurrentHashMap...), since the
			// declared type of a map is often an interface
			notIn( COMPAT + "JdkCompat", toStatic( null, "computeIfPresent", 2, MAP_COMPUTE_IF_PRESENT ) ),
			toStatic( "java.nio.charset.Charset", "toString", 0, CHARSET_TO_STRING ),
			retarget( "java.util.Collections", "unmodifiableSortedSet", 1, UNMODIFIABLE_SORTED_SET ),
			toStatic( "java.io.File", "toPath", 0, FILE_TO_PATH ),
			toStatic( "java.lang.Class", "getResource", 1, CLASS_GET_RESOURCE ),

			// Standard input. In ConsoleInputThread, the chain FileDescriptor.in -> FileInputStream ->
			// getChannel -> Channels.newInputStream becomes a single call to Stdin.newInputStream; in
			// ConsoleService, the reads from System.console() come from Stdin as well.
			in( CONSOLE_INPUT_THREAD, delete( "java.io.FileInputStream", "<init>" ) ),
			in( CONSOLE_INPUT_THREAD, delete( "java.io.FileInputStream", "close" ) ),
			in( CONSOLE_INPUT_THREAD, toNull( "java.io.FileInputStream", "getChannel" ) ),
			in( CONSOLE_INPUT_THREAD, retarget( "java.nio.channels.Channels", "newInputStream", 1, STDIN_STREAM ) ),
			in( CONSOLE_SERVICE, toStatic( "java.io.Console", "readLine", 0, CONSOLE_READ_LINE ) ),
			in( CONSOLE_SERVICE, toStatic( "java.io.Console", "readPassword", 0, CONSOLE_READ_PASSWORD ) ) );

		/**
		 * Rewrites a class: removes the methods listed in {@code REMOVE}, then applies the rules to every
		 * instruction of every method.
		 *
		 * @param holder the class to transform
		 * @param ctx the transformation context
		 */
		@Override
		public void transformClass( ClassHolder holder, ClassHolderTransformerContext ctx ) {
			current = holder.getName();
			removeMethods( holder );
			for( MethodHolder method : holder.getMethods() ) {
				Program program = method.getProgram();
				if( program == null ) {
					// Abstract or native method
					continue;
				}
				for( int i = 0; i < program.basicBlockCount(); i++ ) {
					/*
					 * The instructions are copied before visiting them, because rules may replace or delete them, which
					 * would break an iteration over the basic block itself.
					 */
					List< Instruction > instructions = new ArrayList<>();
					for( Instruction ins : program.basicBlockAt( i ) ) {
						instructions.add( ins );
					}
					for( Instruction ins : instructions ) {
						if( ins instanceof InvokeInstruction ) {
							rewriteInvoke( (InvokeInstruction) ins );
						} else if( ins instanceof ConstructInstruction ) {
							rewriteConstruct( (ConstructInstruction) ins );
						} else if( ins instanceof GetFieldInstruction ) {
							rewriteGetField( (GetFieldInstruction) ins );
						} else if( ins instanceof BinaryInstruction ) {
							checkDivision( (BinaryInstruction) ins );
						}
					}
				}
			}
		}

		private void removeMethods( ClassHolder holder ) {
			Set< String > drop = REMOVE.get( holder.getName() );
			if( drop == null ) {
				return;
			}
			for( MethodHolder method : new ArrayList<>( holder.getMethods() ) ) {
				if( drop.contains( method.getName() ) ) {
					holder.removeMethod( method );
				}
			}
		}

		private void rewriteInvoke( InvokeInstruction inv ) {
			for( Predicate< InvokeInstruction > rule : invokeRules ) {
				if( rule.test( inv ) ) {
					return;
				}
			}
		}

		/*
		 * Rewrites a "new" instruction. The constructor call that follows it is handled by the invocation
		 * rules: redirectedConstructor for NEW_TYPE classes, delete for the others.
		 */
		private void rewriteConstruct( ConstructInstruction c ) {
			String type = c.getType();
			if( NEW_TYPE.containsKey( type ) ) {
				c.setType( NEW_TYPE.get( type ) );
			} else if( type.equals( SELECTOR_THREAD ) ) {
				replaceWithNull( c, c.getReceiver() );
			} else if( current.equals( LOCAL_COMM_CHANNEL ) && type.equals( "java.lang.ref.WeakReference" ) ) {
				c.setType( LOCAL_CHANNEL_REFERENCE );
			} else if( current.equals( CONSOLE_INPUT_THREAD ) && type.equals( "java.io.FileInputStream" ) ) {
				// Standard input comes from Stdin.newInputStream instead
				replaceWithNull( c, c.getReceiver() );
			}
		}

		/*
		 * FileDescriptor.in does not exist in the browser. Its only use, the FileInputStream constructor in
		 * ConsoleInputThread, is removed by the invocation rules, so the read becomes null.
		 */
		private void rewriteGetField( GetFieldInstruction g ) {
			if( current.equals( CONSOLE_INPUT_THREAD ) && g.getInstance() == null
				&& g.getField().getClassName().equals( "java.io.FileDescriptor" )
				&& g.getField().getFieldName().equals( "in" ) ) {
				replaceWithNull( g, g.getReceiver() );
			}
		}

		/*
		 * Puts a call to JdkCompat.checkDivisor before an int or long division or remainder in the classes
		 * of Jolie (jolie.*, joliex.*): in the JavaScript TeaVM produces, a zero divisor does not raise
		 * ArithmeticException, which Jolie turns into the fault of the same name. Other classes are left as
		 * they are, to keep their code unchanged.
		 */
		private void checkDivision( BinaryInstruction b ) {
			if( b.getOperation() != BinaryOperation.DIVIDE && b.getOperation() != BinaryOperation.MODULO ) {
				return;
			}
			if( !(current.startsWith( "jolie." ) || current.startsWith( "joliex." )) || current.startsWith( COMPAT ) ) {
				return;
			}
			MethodReference check;
			if( b.getOperandType() == NumericOperandType.INT ) {
				check = CHECK_INT_DIVISOR;
			} else if( b.getOperandType() == NumericOperandType.LONG ) {
				check = CHECK_LONG_DIVISOR;
			} else {
				return;
			}
			InvokeInstruction call = new InvokeInstruction();
			call.setType( InvocationType.SPECIAL );
			call.setMethod( check );
			call.setArguments( b.getSecondOperand() );
			call.setLocation( b.getLocation() );
			b.insertPrevious( call );
		}

		/*
		 * Rewrites Paths.get( URI ) only. Paths.get( String, String... ) works in TeaVM and is left as it
		 * is.
		 */
		private boolean pathsGetUri( InvokeInstruction inv ) {
			MethodReference m = inv.getMethod();
			if( matches( inv, "java.nio.file.Paths", "get", 1 )
				&& m.parameterType( 0 ).equals( obj( "java.net.URI" ) ) ) {
				inv.setMethod( PATHS_GET );
				return true;
			}
			return false;
		}

		/*
		 * Rewrites the constructor call Thread( ThreadGroup, String ) as Thread( String ), since TeaVM has
		 * no thread groups. Only the call changes, not the object being initialised, so this also works for
		 * super( group, name ) calls in subclasses of Thread.
		 */
		private boolean threadWithoutGroup( InvokeInstruction inv ) {
			if( matches( inv, "java.lang.Thread", "<init>", 2 )
				&& inv.getMethod().parameterType( 0 ).equals( obj( "java.lang.ThreadGroup" ) ) ) {
				Variable name = inv.getArguments().get( 1 );
				inv.setMethod( THREAD_INIT_NAME );
				inv.setArguments( name );
				return true;
			}
			return false;
		}

		/*
		 * Redirects the constructor call of WeakReference to LocalChannelReference, which has the same
		 * constructor (used only in LocalCommChannel, see the rules).
		 */
		private boolean localChannelReference( InvokeInstruction inv ) {
			MethodReference m = inv.getMethod();
			if( m.getClassName().equals( "java.lang.ref.WeakReference" ) && m.getName().equals( "<init>" )
				&& inv.getArguments().size() == 1 ) {
				inv.setMethod( new MethodReference( LOCAL_CHANNEL_REFERENCE, m.getDescriptor() ) );
				return true;
			}
			return false;
		}

		/*
		 * Redirects the constructor call of a NEW_TYPE class to the constructor of its replacement, which
		 * must have the same descriptor.
		 */
		private boolean redirectedConstructor( InvokeInstruction inv ) {
			MethodReference m = inv.getMethod();
			String replacement = NEW_TYPE.get( m.getClassName() );
			if( replacement != null && m.getName().equals( "<init>" ) ) {
				inv.setMethod( new MethodReference( replacement, m.getDescriptor() ) );
				return true;
			}
			return false;
		}

		/*
		 * Returns true if the invocation calls the given method. A null owner matches any class, and
		 * ANY_ARGS matches any number of arguments.
		 */
		private static boolean matches( InvokeInstruction inv, String owner, String name, int argc ) {
			MethodReference m = inv.getMethod();
			return (owner == null || m.getClassName().equals( owner ))
				&& m.getName().equals( name )
				&& (argc == ANY_ARGS || inv.getArguments().size() == argc);
		}

		/*
		 * A rule that redirects a static call to another static method with the same arguments.
		 */
		private static Predicate< InvokeInstruction > retarget( String owner, String name, int argc,
			MethodReference target ) {
			return inv -> {
				if( inv.getInstance() != null || !matches( inv, owner, name, argc ) ) {
					return false;
				}
				inv.setMethod( target );
				return true;
			};
		}

		/*
		 * A rule that turns an instance call into a static call, passing the former receiver as the first
		 * argument. TeaVM has no separate invocation type for static calls: a SPECIAL invocation without an
		 * instance is a static call.
		 */
		private static Predicate< InvokeInstruction > toStatic( String owner, String name, int argc,
			MethodReference target ) {
			return inv -> {
				if( inv.getInstance() == null || !matches( inv, owner, name, argc ) ) {
					return false;
				}
				List< ? extends Variable > args = inv.getArguments();
				Variable[] newArgs = new Variable[ args.size() + 1 ];
				newArgs[ 0 ] = inv.getInstance();
				for( int i = 0; i < args.size(); i++ ) {
					newArgs[ i + 1 ] = args.get( i );
				}
				inv.setType( InvocationType.SPECIAL );
				inv.setMethod( target );
				inv.setInstance( null );
				inv.setArguments( newArgs );
				return true;
			};
		}

		/*
		 * A rule that removes a call entirely, whatever its arguments. Only suitable for calls whose result
		 * is not used.
		 */
		private static Predicate< InvokeInstruction > delete( String owner, String name ) {
			return inv -> {
				if( !matches( inv, owner, name, ANY_ARGS ) ) {
					return false;
				}
				inv.delete();
				return true;
			};
		}

		/*
		 * A rule that replaces a call, whatever its arguments, with the constant null.
		 */
		private static Predicate< InvokeInstruction > toNull( String owner, String name ) {
			return inv -> {
				if( !matches( inv, owner, name, ANY_ARGS ) ) {
					return false;
				}
				if( inv.getReceiver() == null ) {
					inv.delete();
				} else {
					replaceWithNull( inv, inv.getReceiver() );
				}
				return true;
			};
		}

		/*
		 * Restricts a rule to the methods of one class.
		 */
		private Predicate< InvokeInstruction > in( String className, Predicate< InvokeInstruction > rule ) {
			return inv -> current.equals( className ) && rule.test( inv );
		}

		/*
		 * Applies a rule everywhere except in one class, typically the replacement class itself, which
		 * still needs to call the original method.
		 */
		private Predicate< InvokeInstruction > notIn( String className, Predicate< InvokeInstruction > rule ) {
			return inv -> !current.equals( className ) && rule.test( inv );
		}

		private static void replaceWithNull( Instruction ins, Variable receiver ) {
			NullConstantInstruction n = new NullConstantInstruction();
			n.setReceiver( receiver );
			ins.replace( n );
		}
	}
}
