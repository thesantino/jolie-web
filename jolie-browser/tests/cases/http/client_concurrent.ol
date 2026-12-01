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
    spawn( i over 5 ) in results {
        req.text = "c" + i;
        echo@Echo( req )( results )
    };
    for( i = 0, i < #results, i++ ) {
        println@Console( "results[" + i + "] = " + results[ i ].text )()
    }
}
