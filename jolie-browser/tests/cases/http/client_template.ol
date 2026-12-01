include "console.iol"

interface EchoIface {
    RequestResponse:
        echo( undefined )( undefined ),
        fail( undefined )( undefined ) throws TestFault( string )
}

outputPort Echo {
    location: "socket://localhost:8080"
    protocol: http {
        format = "json"
        osc.echo.template = "/echo{?text}"
        osc.echo.method = "get"
    }
    interfaces: EchoIface
}

main {
    install( IOException => println@Console( "client got IOException" )() );
    req.text = "hello";
    echo@Echo( req )( res );
    println@Console( "template echo: text=" + res.text + " served=" + res.served )()
}
