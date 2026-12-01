// Startup: the smallest program that prints something. bench.js measures it from the outside:
// process start (JVM) or worker creation (browser) to the first output and to the end.
include "console.iol"

main {
    println@Console( "ready" )()
}
