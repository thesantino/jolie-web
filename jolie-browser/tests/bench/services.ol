// Embedded Java services: many small calls (the cost of a call through JavaService and reflection),
// and JSON conversion of a value with 500 children, both ways.
include "console.iol"
include "time.iol"
include "string_utils.iol"
include "json_utils.iol"

main {
    getCurrentTimeMillis@Time()( t0 );
    total = 0;
    for( i = 0, i < 5000, i++ ) {
        length@StringUtils( "hello" )( n );
        total = total + n
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK java-calls " + total )();
    println@Console( "BENCH java-calls " + (t1 - t0) )();

    for( i = 0, i < 500, i++ ) {
        v.items[ i ].id = i;
        v.items[ i ].name = "item " + i
    };
    getCurrentTimeMillis@Time()( t0 );
    for( k = 0, k < 20, k++ ) {
        getJsonString@JsonUtils( v )( json );
        getJsonValue@JsonUtils( json )( back )
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK json " + #back.items )();
    println@Console( "BENCH json " + (t1 - t0) )()
}
