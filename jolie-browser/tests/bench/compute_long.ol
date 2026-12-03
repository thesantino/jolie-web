// The arithmetic of compute.ol, repeated in one process: the first round is timed on its own
// (arithmetic-first: interpreter not yet warmed up, as in compute.ol), then four more rounds run
// untimed as warm-up, then ten rounds are timed together (arithmetic-warm-x10). On the JVM the
// warm-up lets the JIT compile the interpreter's hot paths; in the browser it does the same for the
// JavaScript engine. Each round is the loop of compute.ol, with the same result.
include "console.iol"
include "time.iol"

define round {
    sum = 0;
    for( i = 0, i < 100000, i++ ) {
        sum = sum + i % 7
    }
}

main {
    getCurrentTimeMillis@Time()( t0 );
    round;
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "BENCH arithmetic-first " + (t1 - t0) )();

    // Warm-up, not measured: with the first round, five rounds in all
    for( w = 1, w < 5, w++ ) {
        round
    };

    getCurrentTimeMillis@Time()( t0 );
    for( r = 0, r < 10, r++ ) {
        round
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK arithmetic " + sum )();
    println@Console( "BENCH arithmetic-warm-x10 " + (t1 - t0) )()
}
