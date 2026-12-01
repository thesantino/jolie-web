include "console.iol"

interface EchoIface {
    RequestResponse:
        echo( undefined )( undefined ),
        fail( undefined )( undefined ) throws TestFault( string )
}

inputPort EchoIn {
    location: "socket://localhost:8090"
    protocol: sodep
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
