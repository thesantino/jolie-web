include "console.iol"

main {
    print@Console( "What is your name? " )();
    readLine@Console()( name );
    println@Console( "Hello, " + name + "!" )();

    registerForInput@Console()();
    println@Console( "Type lines; quit ends the program." )();
    line = "";
    while( line != "quit" ) {
        in( line );
        println@Console( "got: " + line )()
    }
}
