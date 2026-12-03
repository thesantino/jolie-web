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

package jolie.compat;

import org.teavm.jso.JSBody;

/**
 * Options for diagnosing problems, set by the page for a program (see the "start" and "exec"
 * messages of worker.js). They are off unless the page asks for them.
 *
 * @author Santino Paja
 */
public final class DebugOptions {
	private DebugOptions() {}

	/**
	 * Returns {@code true} if errors logged by the interpreter should include their stack trace, as
	 * with the {@code --stackTraces} option of the command line interface.
	 *
	 * @return {@code true} if stack traces are requested
	 */
	@JSBody( script = "return !!self.jolieStackTraces;" )
	public static native boolean stackTraces();
}
