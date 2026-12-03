// The round trips of sodep_client.ol, more of them and after a warm-up: the first call opens the
// connection (not timed), the next 500 are timed on their own (sodep-first-500, the number of
// sodep_client.ol), 1500 more run untimed as warm-up, then 5000 are timed (sodep-warm-5000).
// Through the page's virtual network in the browser, over TCP on localhost on the JVM.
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
