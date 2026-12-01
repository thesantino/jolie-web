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

package jolie.runtime.embedding;

import jolie.Interpreter;
import jolie.compat.JavaServices;
import jolie.runtime.JavaService;
import jolie.runtime.expression.Expression;

/**
 * Loads embedded Java services in the browser build, e.g. those of {@code embedded { Java: "..." }}
 * and of the standard library's include files. On the JVM, the Java service loader creates the
 * service from its class name through reflection; here the instance comes from the registry in
 * {@link JavaServices}, and is connected to the interpreter as the original does.
 *
 * {@code jolie.compat.Embedding} sends only Java service configurations here, so the configuration
 * is always an external one, whose service path is the class name.
 *
 * @author Santino Paja
 */
public class BrowserServiceLoaderFactory implements EmbeddedServiceLoaderFactory {
	/**
	 * Creates the loader of a Java service.
	 *
	 * @param interpreter the interpreter that embeds the service
	 * @param configuration the configuration of a Java service
	 * @param channelDest where the channel to the service is stored
	 * @return the loader
	 */
	@Override
	public EmbeddedServiceLoader createLoader( Interpreter interpreter,
		EmbeddedServiceLoader.EmbeddedServiceConfiguration configuration, Expression channelDest )
		throws EmbeddedServiceLoaderCreationException {
		String className =
			((EmbeddedServiceLoader.ExternalEmbeddedServiceConfiguration) configuration).servicePath();
		return new Loader( channelDest, interpreter, className );
	}

	/*
	 * Creates the service when the interpreter loads its embedded services, and gives the interpreter a
	 * channel to it.
	 */
	private static class Loader extends EmbeddedServiceLoader {
		private final Interpreter interpreter;
		private final String className;

		Loader( Expression channelDest, Interpreter interpreter, String className ) {
			super( channelDest );
			this.interpreter = interpreter;
			this.className = className;
		}

		/*
		 * A service that is not registered, or whose constructor fails, is reported as a loading error, as
		 * on the JVM, rather than as an unchecked exception.
		 */
		@Override
		public void load()
			throws EmbeddedServiceLoadingException {
			JavaService s;
			try {
				s = JavaServices.create( null, className );
			} catch( RuntimeException e ) {
				throw new EmbeddedServiceLoadingException( e );
			}
			s.setInterpreter( interpreter );
			setChannel( new JavaCommChannel( s ) );
		}
	}
}
