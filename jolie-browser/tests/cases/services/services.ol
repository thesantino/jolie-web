include "console.iol"
include "time.iol"
include "string_utils.iol"
include "math.iol"
include "json_utils.iol"

service Main {

  define check {
    if( got == want ) {
      pass++;
      println@Console( "PASS " + name )()
    } else {
      fail++;
      println@Console( "FAIL " + name + ": got [" + got + "] want [" + want + "]" )()
    }
  }

  main {
    pass = 0;
    fail = 0;

    scope( tests ) {
      install( default => println@Console( "FAULT during: " + name )() );

      /* ---------- StringUtils ---------- */
      name = "length";
      length@StringUtils( "Jolie" )( n );
      got = "" + n; want = "5"; check;

      name = "startsWith"; undef( a );
      a = "Jolie"; a.prefix = "Jo";
      startsWith@StringUtils( a )( b );
      got = "" + b; want = "true"; check;

      name = "endsWith"; undef( a );
      a = "Jolie"; a.suffix = "ie";
      endsWith@StringUtils( a )( b );
      got = "" + b; want = "true"; check;

      name = "contains"; undef( a );
      a = "Jolie"; a.substring = "ol";
      contains@StringUtils( a )( b );
      got = "" + b; want = "true"; check;

      name = "indexOf"; undef( a );
      a = "Jolie"; a.word = "li";
      indexOf@StringUtils( a )( i );
      got = "" + i; want = "2"; check;

      name = "substring"; undef( a );
      a = "Jolie"; a.begin = 1; a.end = 3;
      substring@StringUtils( a )( s );
      got = s; want = "ol"; check;

      name = "trim";
      trim@StringUtils( "  hi  " )( s );
      got = s; want = "hi"; check;

      name = "toLowerCase";
      toLowerCase@StringUtils( "JoLiE" )( s );
      got = s; want = "jolie"; check;

      name = "toUpperCase";
      toUpperCase@StringUtils( "JoLiE" )( s );
      got = s; want = "JOLIE"; check;

      name = "leftPad"; undef( a );
      a = "7"; a.length = 3; a.char = "0";
      leftPad@StringUtils( a )( s );
      got = s; want = "007"; check;

      name = "rightPad"; undef( a );
      a = "7"; a.length = 3; a.char = "0";
      rightPad@StringUtils( a )( s );
      got = s; want = "700"; check;

      name = "join"; undef( j );
      j.piece[0] = "a"; j.piece[1] = "b"; j.delimiter = ",";
      join@StringUtils( j )( s );
      got = s; want = "a,b"; check;

      name = "replaceAll"; undef( a );
      a = "x-y-z"; a.regex = "-"; a.replacement = "+";
      replaceAll@StringUtils( a )( s );
      got = s; want = "x+y+z"; check;

      name = "replaceFirst"; undef( a );
      a = "x-y-z"; a.regex = "-"; a.replacement = "+";
      replaceFirst@StringUtils( a )( s );
      got = s; want = "x+y-z"; check;

      name = "match"; undef( a );
      a = "ab12"; a.regex = "([a-z]+)([0-9]+)";
      match@StringUtils( a )( mr );
      got = "" + mr; want = "1"; check;

      name = "find"; undef( a );
      a = "xx42yy"; a.regex = "[0-9]+";
      find@StringUtils( a )( fr );
      got = "" + fr; want = "1"; check;

      name = "split"; undef( a );
      a = "a,b,c"; a.regex = ",";
      split@StringUtils( a )( parts );
      got = "" + #parts.result; want = "3"; check;

      name = "splitByLength"; undef( a );
      a = "abcdef"; a.length = 2;
      splitByLength@StringUtils( a )( sp );
      got = sp.result[0] + "/" + #sp.result; want = "ab/3"; check;

      name = "sort"; undef( l );
      l.item[0] = "c"; l.item[1] = "a"; l.item[2] = "b";
      sort@StringUtils( l )( sorted );
      got = sorted.item[0] + sorted.item[1] + sorted.item[2]; want = "abc"; check;

      name = "urlEncode";
      urlEncode@StringUtils( "a b&c" )( s );
      got = s; want = "a+b%26c"; check;

      name = "urlDecode";
      urlDecode@StringUtils( "a+b%26c" )( s );
      got = s; want = "a b&c"; check;

      name = "uuid length";
      getRandomUUID@StringUtils()( u );
      length@StringUtils( u )( n );
      got = "" + n; want = "36"; check;

      name = "valueToPrettyString (printed, not checked)";
      valueToPrettyString@StringUtils( a )( s );
      println@Console( s )();

      /* ---------- Math ---------- */
      name = "abs";
      abs@Math( -7 )( v );
      got = "" + v; want = "7"; check;

      name = "pi";
      pi@Math()( v );
      got = "" + v; want = "3.141592653589793"; check;

      name = "round"; undef( x );
      x = 3.14159; x.decimals = 2;
      round@Math( x )( v );
      got = "" + v; want = "3.14"; check;

      name = "pow"; undef( w );
      w.base = 2; w.exponent = 10;
      pow@Math( w )( v );
      got = "" + v; want = "1024.0"; check;

      name = "summation"; undef( w );
      w.from = 2; w.to = 5;
      summation@Math( w )( v );
      got = "" + v; want = "14"; check;

      name = "random in [0,1)";
      random@Math()( v );
      got = "" + ( v >= 0 && v < 1 ); want = "true"; check;

      /* ---------- JsonUtils ---------- */
      name = "getJsonString"; undef( jv );
      jv.name = "Jolie"; jv.age = 7;
      getJsonString@JsonUtils( jv )( js );
      println@Console( "json: " + js )();
      undef( c );
      c = js; c.substring = "\"name\"";
      contains@StringUtils( c )( b );
      got = "" + b; want = "true"; check;

      name = "getJsonValue";
      getJsonValue@JsonUtils( js )( back );
      got = back.name + "/" + back.age; want = "Jolie/7"; check;

      /* ---------- Time ---------- */
      name = "getCurrentTimeMillis";
      getCurrentTimeMillis@Time()( t0 );
      got = "" + ( t0 > 0 ); want = "true"; check;

      name = "sleep 200ms";
      sleep@Time( 200 )();
      getCurrentTimeMillis@Time()( t1 );
      got = "" + ( t1 - t0 >= 190 ); want = "true"; check
    };

    println@Console( "--- " + pass + " passed, " + fail + " failed ---" )()
  }
}