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

import java.lang.ref.WeakReference;

/**
 * The reference of a {@code jolie.net.LocalCommChannel} to the interpreter it sends to, in place of
 * the {@link WeakReference} of the original (see the rules of JolieCompatPlugin). By default it
 * behaves exactly as a weak reference. Two options of the page, for diagnosing the failures with
 * "Sending Channel is closed", which LocalCommChannel raises only when this reference returns
 * {@code null}:
 * <ul>
 * <li>{@link DebugOptions#diagnostics()}: when the reference is found cleared, that is, when the
 * garbage collector has collected the interpreter of a service while a channel to it is still in
 * use, a line is printed on the standard error;</li>
 * <li>{@link DebugOptions#keepEmbedded()}: the reference also holds the interpreter strongly, so
 * that it cannot be collected while the channel exists, as on the JVM, where a waiting service
 * stays reachable through its blocked thread.</li>
 * </ul>
 * If a failure disappears with the second option, and the first one reports a collection without
 * it, the failure is caused by the collection of the interpreter.
 *
 * @param <T> the type of the referent (the interpreter)
 * @author Santino Paja
 */
public class LocalChannelReference< T > extends WeakReference< T > {
	private final T strong;
	private final String name;
	private boolean reported;

	/**
	 * Creates the reference.
	 *
	 * @param referent the interpreter the channel sends to
	 */
	public LocalChannelReference( T referent ) {
		super( referent );
		strong = DebugOptions.keepEmbedded() ? referent : null;
		name = DebugOptions.diagnostics() && referent != null ? describe( referent ) : null;
	}

	@Override
	public T get() {
		T value = super.get();
		if( value == null && strong == null && !reported && DebugOptions.diagnostics() ) {
			reported = true;
			System.err.println( "[diagnostics] a local channel found its interpreter garbage collected: " + name );
		}
		return value != null ? value : strong;
	}

	/*
	 * A name for the interpreter, taken when the reference is created, since the interpreter may be
	 * gone when it is reported.
	 */
	private static String describe( Object referent ) {
		if( referent instanceof jolie.Interpreter ) {
			jolie.Interpreter interpreter = (jolie.Interpreter) referent;
			return interpreter.programFilename() + " (" + interpreter.logPrefix() + ")";
		}
		return String.valueOf( referent );
	}
}
