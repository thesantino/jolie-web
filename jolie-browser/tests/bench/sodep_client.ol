// Request-response round trips over sodep to the server of the sodep test (cases/sodep): through the
// page's virtual network in the browser, over TCP on localhost on the JVM. The first call opens the
// connection and is not timed.
include "console.iol"
include "time.iol"

interface EchoIface {
    RequestResponse:
        echo( undefined )( undefined ),
        fail( undefined )( undefined ) throws TestFault( string )
}

outputPort Echo {
    location: "socket://localhost:8090"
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
