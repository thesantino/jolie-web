// The interpreter itself: arithmetic in a loop, string building, and value trees (building an array,
// deep copy, traversal). Each section prints its time as "BENCH <name> <ms>" and its result as
// "CHECK <name> <value>", which must be the same on the JVM and in the browser.
include "console.iol"
include "time.iol"
include "string_utils.iol"

main {
    getCurrentTimeMillis@Time()( t0 );
    sum = 0;
    for( i = 0, i < 100000, i++ ) {
        sum = sum + i % 7
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK arithmetic " + sum )();
    println@Console( "BENCH arithmetic " + (t1 - t0) )();

    getCurrentTimeMillis@Time()( t0 );
    s = "";
    for( i = 0, i < 5000, i++ ) {
        s = s + "x"
    };
    length@StringUtils( s )( len );
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK strings " + len )();
    println@Console( "BENCH strings " + (t1 - t0) )();

    getCurrentTimeMillis@Time()( t0 );
    for( i = 0, i < 20000, i++ ) {
        a.item[ i ].x = i;
        a.item[ i ].name = "n" + i
    };
    b << a;
    total = 0;
    for( i = 0, i < #b.item, i++ ) {
        total = total + b.item[ i ].x
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK values " + total )();
    println@Console( "BENCH values " + (t1 - t0) )()
}
