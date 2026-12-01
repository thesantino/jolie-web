include "console.iol"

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
    install( IOException => println@Console( "client got IOException" )() );
    scope( s ) {
        install( TestFault => println@Console( "caught TestFault: " + s.TestFault )() );
        req.text = "x";
        fail@Echo( req )()
    };
    req2.text = "after";
    echo@Echo( req2 )( r );
    println@Console( "after fault: " + r.text )()
}
