include "console.iol"
include "file.iol"

main {
    exists@File( "notes/hello.txt" )( ex );
    println@Console( "exists: " + ex )();
    if( ex ) {
        r.filename = "notes/hello.txt";
        readFile@File( r )( content );
        println@Console( "content: " + content )()
    }
}
