include "console.iol"

interface EchoIface {
    RequestResponse:
        echo( undefined )( undefined ),
        fail( undefined )( undefined ) throws TestFault( string )
}

inputPort EchoIn {
    location: "socket://localhost:8080"
    protocol: http { format = "json" }
    interfaces: EchoIface
}

execution { concurrent }

main {
    [ echo( req )( res ) {
        res << req;
        res.served = true
    } ]
    [ fail( req )( res ) {
        throw( TestFault, "boom: " + req.text )
    } ]
}
