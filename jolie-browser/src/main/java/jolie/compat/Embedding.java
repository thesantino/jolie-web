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

import jolie.Interpreter;
import jolie.embedding.jolie.JolieServiceLoaderFactory;
import jolie.runtime.embedding.BrowserServiceLoaderFactory;
import jolie.runtime.embedding.EmbeddedServiceLoader;
import jolie.runtime.embedding.EmbeddedServiceLoaderCreationException;
import jolie.runtime.embedding.EmbeddedServiceLoaderFactory;
import jolie.runtime.expression.Expression;

/**
 * The embedding factories of the browser build. JolieCompatPlugin redirects
 * {@code Interpreter.getEmbeddedServiceLoaderFactory} here: on the JVM, the interpreter finds the
 * factory of an embedding family by loading the extension that declares it, which a browser cannot
 * do.
 *
 * Only the "Jolie" family is provided, and it chooses the loader by the type of the embedded
 * service:
 * <ul>
 * <li>Java services are created by {@link BrowserServiceLoaderFactory}, from the registry in
 * {@link JavaServices}, since their classes cannot be loaded by name;</li>
 * <li>everything else (services declared in the program, and external Jolie files as in
 * {@code embedded { Jolie: "x.ol" }}, used for instance by metajolie.iol) is handled by the
 * unmodified upstream factory of the legacy embedding extension, which runs the service in a child
 * interpreter.</li>
 * </ul>
 *
 * Only Java services take the browser path because BrowserServiceLoaderFactory treats every
 * configuration it receives as a Java service configuration.
 *
 * @author Santino Paja
 */
public final class Embedding {
	private static final EmbeddedServiceLoaderFactory UPSTREAM = new JolieServiceLoaderFactory();
	private static final EmbeddedServiceLoaderFactory BROWSER = new BrowserServiceLoaderFactory();

	private static final EmbeddedServiceLoaderFactory JOLIE_FAMILY = new EmbeddedServiceLoaderFactory() {
		@Override
		public EmbeddedServiceLoader createLoader( Interpreter interpreter,
			EmbeddedServiceLoader.EmbeddedServiceConfiguration configuration, Expression channelDest )
			throws EmbeddedServiceLoaderCreationException {
			boolean javaService = "JAVA".equals( configuration.type().name() );
			return (javaService ? BROWSER : UPSTREAM).createLoader( interpreter, configuration, channelDest );
		}
	};

	private Embedding() {}

	/**
	 * Replaces {@code Interpreter.getEmbeddedServiceLoaderFactory}.
	 *
	 * @param i the interpreter of the replaced call
	 * @param name the name of the embedding family
	 * @return the factory of the "Jolie" family, or {@code null} for any other family, which the
	 *         interpreter then reports as unsupported
	 */
	public static EmbeddedServiceLoaderFactory factory( Interpreter i, String name ) {
		return "Jolie".equals( name ) ? JOLIE_FAMILY : null;
	}
}
