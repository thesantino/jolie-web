// Run by exec.ol with the jolie command: prints its arguments, on standard output.
include "console.iol"

main {
	s = "child:";
	for( i = 0, i < #args, i++ ) {
		s = s + " " + args[i]
	}
	println@Console( s )()
}
