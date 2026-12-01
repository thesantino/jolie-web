include "console.iol"
include "string_utils.iol"
include "converter.iol"
include "html_utils.iol"
include "message_digest.iol"
include "queue_utils.iol"
include "semaphore_utils.iol"
include "security_utils.iol"
include "uri_templates.iol"
include "zip_utils.iol"

main {
    // ---- Converter: string <-> raw <-> base64
    s = "héllo";
    s.charset = "UTF-8";
    stringToRaw@Converter( s )( raw );
    rawToBase64@Converter( raw )( b64 );
    println@Console( "converter base64: " + b64 )();
    base64ToRaw@Converter( b64 )( raw2 );
    rs = raw2;
    rs.charset = "UTF-8";
    rawToString@Converter( rs )( back );
    println@Console( "converter roundtrip: " + back )();

    // ---- HTMLUtils
    escapeHTML@HTMLUtils( "<a href=\"x\">Tom & Jerry</a>" )( esc );
    println@Console( "html escaped: " + esc )();
    unescapeHTML@HTMLUtils( esc )( unesc );
    println@Console( "html unescaped: " + unesc )();

    // ---- MessageDigest (expected 5d41402abc4b2a76b9719d911017c592)
    md5@MessageDigest( "hello" )( h );
    println@Console( "md5(hello): " + h )();

    // ---- QueueUtils
    new_queue@QueueUtils( "q" )( created );
    pr.queue_name = "q";
    pr.element = "first";
    push@QueueUtils( pr )( );
    pr.element = "second";
    push@QueueUtils( pr )( );
    size@QueueUtils( "q" )( n );
    poll@QueueUtils( "q" )( head );
    println@Console( "queue created=" + created + " size=" + n + " poll=" + head )();

    // ---- SemaphoreUtils (release first: acquire on an empty semaphore would block)
    sr.name = "sem";
    sr.permits = 1;
    release@SemaphoreUtils( sr )( released );
    acquire@SemaphoreUtils( sr )( acquired );
    println@Console( "semaphore released=" + released + " acquired=" + acquired )();

    // ---- SecurityUtils
    rq.size = 16;
    secureRandom@SecurityUtils( rq )( rnd );
    rawToBase64@Converter( rnd )( rnd64 );
    length@StringUtils( rnd64 )( rndLen );
    createSecureToken@SecurityUtils()( token );
    length@StringUtils( token )( tokenLen );
    println@Console( "secureRandom 16 bytes -> base64 length " + rndLen + ", token length " + tokenLen )();

    // ---- UriTemplates
    er.template = "/users/{id}{?q}";
    er.params.id = 42;
    er.params.q = "a b";
    expand@UriTemplates( er )( uri );
    println@Console( "uri expand: " + uri )();
    mr.template = "/users/{id}";
    mr.uri = "/users/42";
    match@UriTemplates( mr )( m );
    println@Console( "uri match: " + m + " id=" + m.id )();

    // ---- ZipUtils (in memory; unzip/readEntry need files)
    zr.( "a.txt" ) = raw;
    zip@ZipUtils( zr )( z );
    rawToBase64@Converter( z )( z64 );
    length@StringUtils( z64 )( zLen );
    println@Console( "zip of one entry -> base64 length " + zLen )()
}
