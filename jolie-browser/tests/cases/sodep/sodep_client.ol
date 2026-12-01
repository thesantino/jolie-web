include "console.iol"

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
    install( IOException => println@Console( "client got IOException" )() );

    // 1. echo with nested data and an array
    req.text = "hello";
    req.n = 42;
    req.nested.a = "x";
    req.nested.b[0] = 1;
    req.nested.b[1] = 2;
    req.nested.b[2] = 3;
    echo@Echo( req )( res );
    println@Console( "echo: text=" + res.text + " n=" + res.n + " a=" + res.nested.a
        + " b#=" + #res.nested.b + " served=" + res.served )();

    // 2. typed fault (sodep carries it, unlike http/json)
    scope( s ) {
        install( TestFault => println@Console( "caught TestFault: " + s.TestFault )() );
        f.text = "x";
        fail@Echo( f )()
    };

    // 3. connection still usable after the fault
    a.text = "after";
    echo@Echo( a )( r );
    println@Console( "after fault: " + r.text )();

    // 4. parallel calls
    spawn( i over 5 ) in results {
        p.text = "c" + i;
        echo@Echo( p )( results )
    };
    for( i = 0, i < #results, i++ ) {
        println@Console( "results[" + i + "] = " + results[ i ].text )()
    }
}
