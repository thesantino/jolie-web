// Run by exec.ol with the jolie command: calls a port where nothing listens, and does not handle
// the resulting IOException, which ends the program with an error on standard error.
include "console.iol"

interface NobodyIface {
	RequestResponse: hello( string )( string )
}

outputPort Nobody {
	location: "socket://localhost:9899"
	protocol: sodep
	interfaces: NobodyIface
}

main {
	hello@Nobody( "anyone?" )( reply );
	println@Console( reply )()
}
