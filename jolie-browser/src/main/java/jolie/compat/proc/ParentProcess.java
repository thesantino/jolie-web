/*
 * Copyright (C) 2026 Santino Paja
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
 * MA 02110-1301  USA
 */

package jolie.compat.proc;

import java.io.OutputStream;
import org.teavm.jso.JSBody;

/**
 * The other side of {@link Processes}: used in a worker that runs a program as a process of another
 * program (JolieJS.exec). Its standard output and standard error go to the parent program instead
 * of the page, and its exit code is reported to the parent when it ends.
 *
 * @author Santino Paja
 */
public final class ParentProcess {
	private ParentProcess() {}

	/**
	 * Returns a stream to one of the standard streams of the parent's view of this process.
	 *
	 * @param fd 1 for standard output, 2 for standard error
	 * @return the stream; bytes are sent as they are written
	 */
	public static OutputStream stream( int fd ) {
		return new OutputStream() {
			@Override
			public void write( int b ) {
				write( new byte[] { (byte) b }, 0, 1 );
			}

			@Override
			public void write( byte[] b, int off, int len ) {
				char[] chars = new char[ len ];
				for( int i = 0; i < len; i++ ) {
					chars[ i ] = (char) (b[ off + i ] & 0xff);
				}
				send( fd, new String( chars ) );
			}
		};
	}

	/**
	 * Records the exit code that worker.js reports to the parent when the program ends (see jolieExited
	 * in worker.js).
	 *
	 * @param code the exit code
	 */
	@JSBody( params = "code", script = "self.jolieExitCode = code;" )
	public static native void exitCode( int code );

	@JSBody( params = { "fd", "data" }, script = "if (self.jolieStream) self.jolieStream(fd, data);" )
	private static native void send( int fd, String data );
}
