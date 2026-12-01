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

import org.teavm.extension.spi.substitution.SubstitutionPolicy;
import org.teavm.extension.spi.substitution.SubstitutionSink;

/**
 * Tells TeaVM to compile whole packages, which the browser build lacks, from replacement classes in
 * {@code jolie.compat.shim}: a reference to {@code javax.xml.parsers.DocumentBuilderFactory}, for
 * example, is compiled as a reference to
 * {@code jolie.compat.shim.javax.xml.parsers.DocumentBuilderFactory}. Each mapping covers the
 * package and all its subpackages.
 *
 * TeaVM's own class library replaces JDK classes with its T-prefixed classes, but only for the
 * {@code java.*} packages; this policy does the same for the other packages Jolie needs:
 * <ul>
 * <li>{@code javax.xml}, {@code org.w3c.dom} and {@code org.xml.sax}: TeaVM has no XML APIs. The
 * replacements are stubs that let the http protocol be created and used with formats other than
 * XML; actual XML processing throws an exception.</li>
 * <li>{@code jolie.cli}: the command line module is not part of the browser build, but MetaJolie
 * and Inspector use its parser to configure the programs they analyse. The replacement understands
 * the arguments they pass.</li>
 * </ul>
 *
 * Every class of these packages that the compiled code refers to must have a replacement, otherwise
 * the build fails with a missing class. The policy is registered through
 * {@code META-INF/services/org.teavm.extension.spi.substitution.SubstitutionPolicy}.
 *
 * @author Santino Paja
 */
public class BrowserSubstitutionPolicy implements SubstitutionPolicy {
	private static final String SHIM_ROOT = "jolie.compat.shim.";

	/**
	 * Registers the package mappings.
	 *
	 * @param sink where the mappings are registered
	 */
	@Override
	public void contribute( SubstitutionSink sink ) {
		sink.substitutePackage( "javax.xml", SHIM_ROOT + "javax.xml" );
		sink.substitutePackage( "org.w3c.dom", SHIM_ROOT + "org.w3c.dom" );
		sink.substitutePackage( "org.xml.sax", SHIM_ROOT + "org.xml.sax" );
		sink.substitutePackage( "jolie.cli", SHIM_ROOT + "jolie.cli" );
	}
}
