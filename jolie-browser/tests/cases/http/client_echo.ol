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
    req.text = "hello";
    req.n = 42;
    req.nested.a = "x";
    req.nested.b[0] = 1;
    req.nested.b[1] = 2;
    req.nested.b[2] = 3;
    echo@Echo( req )( res );
    println@Console( "text=" + res.text + " n=" + res.n + " a=" + res.nested.a
        + " b#=" + #res.nested.b + " served=" + res.served )()
}
