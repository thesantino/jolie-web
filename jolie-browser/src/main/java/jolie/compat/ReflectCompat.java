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

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * {@code Method.invoke} with the JDK's handling of exceptions. In the JDK, an exception thrown by
 * the invoked method reaches the caller wrapped in an {@link InvocationTargetException}; TeaVM's
 * implementation lets it through unwrapped. The interpreter relies on the wrapping: JavaService
 * turns an InvocationTargetException into the fault response of an operation, so without it a fault
 * thrown by a Java service (e.g., IOException from Exec, FileNotFound from File) escapes the call,
 * and the program waiting for the response never gets one. JolieCompatPlugin redirects every call
 * of {@code Method.invoke} here.
 *
 * @author Santino Paja
 */
public final class ReflectCompat {
	private ReflectCompat() {}

	/**
	 * Replaces {@code Method.invoke}.
	 *
	 * @param method the method of the replaced call
	 * @param obj the object to invoke the method on, or {@code null} for a static method
	 * @param args the arguments
	 * @return the result of the method
	 * @throws IllegalAccessException if the method cannot be accessed
	 * @throws InvocationTargetException if the method throws an exception, which becomes its cause
	 */
	public static Object invoke( Method method, Object obj, Object[] args )
		throws IllegalAccessException, InvocationTargetException {
		try {
			return method.invoke( obj, args );
		} catch( IllegalAccessException | InvocationTargetException e ) {
			throw e;
		} catch( Throwable t ) {
			/*
			 * TeaVM checks the arguments before the call and throws IllegalArgumentException if they do not
			 * fit; that case cannot be told apart from an IllegalArgumentException thrown by the method, and is
			 * wrapped too. The interpreter builds the arguments from the method's own parameter types, so it
			 * does not occur there.
			 */
			throw new InvocationTargetException( t );
		}
	}
}
