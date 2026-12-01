include "console.iol"
include "file.iol"

main {
    mkdir@File( "notes" )( );
    w.filename = "notes/hello.txt";
    w.content = "written by the first program";
    writeFile@File( w )();
    println@Console( "wrote notes/hello.txt" )()
}
