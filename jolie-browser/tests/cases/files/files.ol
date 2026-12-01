include "console.iol"
include "file.iol"
include "ini_utils.iol"

main {
    // directory + plain text
    mkdir@File( "ftest" )( made );
    println@Console( "mkdir: " + made )();

    w.filename = "ftest/hello.txt";
    w.content = "hello file";
    writeFile@File( w )();

    exists@File( "ftest/hello.txt" )( ex );
    isDirectory@File( "ftest" )( isDir );
    println@Console( "exists: " + ex + ", isDirectory(ftest): " + isDir )();

    r.filename = "ftest/hello.txt";
    readFile@File( r )( content );
    println@Console( "read: " + content )();

    a.filename = "ftest/hello.txt";
    a.content = " + more";
    a.append = 1;
    writeFile@File( a )();
    readFile@File( r )( content2 );
    println@Console( "after append: " + content2 )();

    // json format
    j.filename = "ftest/data.json";
    j.format = "json";
    j.content.name = "Jolie";
    j.content.n = 7;
    writeFile@File( j )();
    rj.filename = "ftest/data.json";
    rj.format = "json";
    readFile@File( rj )( data );
    println@Console( "json roundtrip: name=" + data.name + " n=" + data.n )();

    // IniUtils on a file written by FileService
    i.filename = "ftest/conf.ini";
    i.content = "[server]\nport = 8080\nhost = localhost\n";
    writeFile@File( i )();
    parseIniFile@IniUtils( "ftest/conf.ini" )( ini );
    println@Console( "ini: port=" + ini.server.port + " host=" + ini.server.host )();

    // MIME types (activation's built-in table)
    getMimeType@File( "ftest/hello.txt" )( mt1 );
    getMimeType@File( "ftest/data.json" )( mt2 );
    println@Console( "mime: " + mt1 + " / " + mt2 )();

    // listing (count only: order is not guaranteed)
    lr.directory = "ftest";
    lr.regex = ".*";
    list@File( lr )( ls );
    println@Console( "list count: " + #ls.result )();

    // cleanup
    delete@File( "ftest/hello.txt" )( del );
    exists@File( "ftest/hello.txt" )( ex2 );
    println@Console( "delete: " + del + ", exists after: " + ex2 )();
    deleteDir@File( "ftest" )( dd );
    println@Console( "deleteDir: " + dd )()
}
