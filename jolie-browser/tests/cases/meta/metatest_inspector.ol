include "console.iol"
include "file.iol"
include "string_utils.iol"
include "inspector.iol"

main {
    // the program to analyse, written by the test itself (same on the JVM and in the browser)
    w.filename = "analyzed.ol";
    w.content = "type Req: void { x: int  tag?: string }\n"
        + "interface CalcIface {\n"
        + "    RequestResponse: twice( Req )( int )\n"
        + "    OneWay: log( string )\n"
        + "}\n"
        + "service Calc {\n"
        + "    execution: concurrent\n"
        + "    inputPort In {\n"
        + "        location: \"socket://localhost:8123\"\n"
        + "        protocol: sodep\n"
        + "        interfaces: CalcIface\n"
        + "    }\n"
        + "    main {\n"
        + "        [ twice( r )( res ) { res = r.x * 2 } ]\n"
        + "        [ log( s ) ]\n"
        + "    }\n"
        + "}\n";
    writeFile@File( w )();

    scope( ports ) {
        install( default => println@Console( "inspectPorts failed: " + ports.default )() );
        ir.filename = "analyzed.ol";
        inspectPorts@Inspector( ir )( portInfo );
        valueToPrettyString@StringUtils( portInfo )( portText );
        println@Console( "=== inspectPorts\n" + portText )()
    };

    scope( types ) {
        install( default => println@Console( "inspectTypes failed: " + types.default )() );
        tr.filename = "analyzed.ol";
        inspectTypes@Inspector( tr )( typeInfo );
        valueToPrettyString@StringUtils( typeInfo )( typeText );
        println@Console( "=== inspectTypes\n" + typeText )()
    }
}
