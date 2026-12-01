// The file system: writing, reading and deleting 200 small files (in memory and persisted to OPFS in
// the browser, on disk on the JVM).
include "console.iol"
include "time.iol"
include "file.iol"
include "string_utils.iol"

main {
    getCurrentTimeMillis@Time()( t0 );
    for( i = 0, i < 200, i++ ) {
        w.filename = "bench_" + i + ".txt";
        w.content = "content of file " + i;
        writeFile@File( w )()
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "BENCH files-write " + (t1 - t0) )();

    getCurrentTimeMillis@Time()( t0 );
    total = 0;
    for( i = 0, i < 200, i++ ) {
        r.filename = "bench_" + i + ".txt";
        readFile@File( r )( content );
        length@StringUtils( content )( n );
        total = total + n
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "CHECK files-read " + total )();
    println@Console( "BENCH files-read " + (t1 - t0) )();

    getCurrentTimeMillis@Time()( t0 );
    for( i = 0, i < 200, i++ ) {
        delete@File( "bench_" + i + ".txt" )( deleted )
    };
    getCurrentTimeMillis@Time()( t1 );
    println@Console( "BENCH files-delete " + (t1 - t0) )()
}
