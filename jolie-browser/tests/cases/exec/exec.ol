// The Exec service running the jolie command, as Jolie's own tests use it: in the browser, each
// process is a program in another worker (see jolie.compat.proc and web/processes.js). The output of
// the child programs differs in format between the JVM and the browser where it is logged (standard
// error), so only the presence of the expected text is printed for it.
include "console.iol"
include "exec.iol"
include "file.iol"
include "runtime.iol"
include "string_utils.iol"

define jolieCommand {
	getenv@Runtime( "windir" )( windir );
	if( windir instanceof void ) {
		cmd = "jolie"
	} else {
		cmd = "jolie.bat"
	}
}

define check {
	undef( c );
	c = text;
	c.substring = expected;
	contains@StringUtils( c )( found );
	println@Console( label + ": " + found )()
}

main {
	jolieCommand;

	// Standard output and arguments, waiting for the end
	undef( req );
	req = cmd;
	req.args[0] = "exec_child.ol";
	req.args[1] = "hello";
	req.args[2] = "world";
	req.waitFor = 1;
	exec@Exec( req )( res );
	// The output is the value of the response, which also has the exitCode child
	text = res;
	trim@StringUtils( text )( out );
	println@Console( "exit code: " + res.exitCode )();
	println@Console( "output: [" + out + "]" )();

	// Standard output echoed to the console while the child runs
	undef( req );
	req = cmd;
	req.args[0] = "exec_child.ol";
	req.args[1] = "echoed";
	req.stdOutConsoleEnable = true;
	req.waitFor = 1;
	exec@Exec( req )( res );
	println@Console( "echoed exit code: " + res.exitCode )();

	// A working directory: the program is found relative to it
	mkdir@File( "procdir" )();
	undef( req );
	req = cmd;
	req.args[0] = "../exec_child.ol";
	req.args[1] = "elsewhere";
	req.workingDirectory = "procdir";
	req.waitFor = 1;
	exec@Exec( req )( res );
	text = res;
	trim@StringUtils( text )( out );
	println@Console( "from procdir: [" + out + "]" )();

	// Standard error: an unhandled fault after a refused connection, as in Jolie's own tests
	undef( req );
	req = cmd;
	req.args[0] = "exec_refused.ol";
	req.stdOutConsoleEnable = true;
	req.waitFor = 1;
	exec@Exec( req )( res );
	valueToPrettyString@StringUtils( res )( text );
	label = "unhandled IOException reported"; expected = "Thrown unhandled fault: IOException"; check;
	label = "ConnectException reported"; expected = "java.net.ConnectException"; check;

	// A program that does not exist on this machine
	scope( missing ) {
		install( IOException => println@Console( "missing program: IOException" )() );
		undef( req );
		req = "no-such-program-for-jolie-tests";
		req.waitFor = 1;
		exec@Exec( req )( res );
		println@Console( "missing program: no fault" )()
	}
}
