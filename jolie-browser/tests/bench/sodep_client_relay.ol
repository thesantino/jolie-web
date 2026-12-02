// The round trips of sodep_client.ol, through the relay: this program runs as node "client", the
// server as node "server", each worker with its own WebSocket to the relay, so every message goes
// worker -> relay -> worker. On the JVM, sodep_client.ol runs instead (over TCP on localhost), so
// the two numbers compare the same work. The first call opens the connection and is not timed.
include "console.iol"
include "time.iol"

interface EchoIface {
    RequestResponse:
        echo( undefined )( undefined ),
        fail( undefined )( undefined ) throws TestFault( string )
}

outputPort Echo {
    location: "socket://server:8090"
    protocol: sodep
    interfaces: EchoIface
}

main {
    req.text = "ping";
    echo@Echo( req )( res );
    getCurrentTimeMillis@Time()( t0 );
    for( i = 0, i < 500, i++ ) {
        echo@Echo( req )( res )
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK sodep-round-trips " + res.text + " " + res.served )();
    println@Console( "BENCH sodep-round-trips " + (t1 - t0) )()
}
