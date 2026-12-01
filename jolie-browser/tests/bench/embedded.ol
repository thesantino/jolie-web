// Calls to a Jolie service embedded in the same program, through a local (in-memory) port: the cost
// of Jolie-to-Jolie communication without a network.
from console import Console
from time import Time

interface CalcIface {
    RequestResponse: twice( int )( int )
}

service Calc {
    execution: concurrent

    inputPort CalcIn {
        location: "local"
        interfaces: CalcIface
    }

    main {
        twice( x )( r ) {
            r = x * 2
        }
    }
}

service Main {
    embed Console as console
    embed Time as time
    embed Calc as calc

    main {
        getCurrentTimeMillis@time()( t0 );
        sum = 0;
        for( i = 0, i < 2000, i++ ) {
            twice@calc( i )( r );
            sum = sum + r
        };
        getCurrentTimeMillis@time()( t1 );
        println@console( "CHECK embedded-calls " + sum )();
        println@console( "BENCH embedded-calls " + (t1 - t0) )()
    }
}
