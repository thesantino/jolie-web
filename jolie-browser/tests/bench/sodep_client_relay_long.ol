// The round trips of sodep_client_long.ol, through the relay: this program runs as node "client",
// the server as node "server", each worker with its own WebSocket to the relay. On the JVM,
// sodep_client_long.ol runs instead (over TCP on localhost). The same phases: the first call opens
// the connection (not timed), the next 500 are timed on their own (sodep-first-500), 1500 more run
// untimed as warm-up, then 5000 are timed (sodep-warm-5000).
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
    println@Console( "BENCH sodep-first-500 " + (t1 - t0) )();

    // Warm-up, not measured
    for( i = 0, i < 1500, i++ ) {
        echo@Echo( req )( res )
    };

    getCurrentTimeMillis@Time()( t0 );
    for( i = 0, i < 5000, i++ ) {
        echo@Echo( req )( res )
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK sodep-round-trips " + res.text + " " + res.served )();
    println@Console( "BENCH sodep-warm-5000 " + (t1 - t0) )()
}
