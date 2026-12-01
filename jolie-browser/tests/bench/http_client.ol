// Request-response round trips over http/json to the server of the http tests (cases/http). The
// first call opens the connection and is not timed.
include "console.iol"
include "time.iol"

interface EchoIface {
    RequestResponse:
        echo( undefined )( undefined ),
        fail( undefined )( undefined ) throws TestFault( string )
}

outputPort Echo {
    location: "socket://localhost:8080"
    protocol: http { format = "json" }
    interfaces: EchoIface
}

main {
    req.text = "ping";
    echo@Echo( req )( res );
    getCurrentTimeMillis@Time()( t0 );
    for( i = 0, i < 200, i++ ) {
        echo@Echo( req )( res )
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK http-round-trips " + res.text + " " + res.served )();
    println@Console( "BENCH http-round-trips " + (t1 - t0) )()
}
