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

/**
 * Replacements for packages that the browser build lacks, compiled in their place by
 * {@code jolie.compat.BrowserSubstitutionPolicy}: a class {@code javax.xml.parsers.DocumentBuilder}
 * referred to by Jolie's code is compiled from
 * {@code jolie.compat.shim.javax.xml.parsers.DocumentBuilder} here, and likewise for every class of
 * the mapped packages.
 *
 * <ul>
 * <li>{@code javax.xml}, {@code org.w3c.dom}, {@code org.xml.sax}: TeaVM has no XML APIs. These are
 * stubs with the same names and signatures as the originals, so that the http protocol, which
 * creates XML parsers and transformers when it starts, can be compiled and created. The factories
 * return objects, and the exceptions work as in the JDK, but the methods that would process XML
 * throw the error of {@code jolie.compat.XmlUnsupported}; the other methods do nothing. So http
 * works with the formats other than XML (e.g. json).</li>
 * <li>{@code jolie.cli}: the command line module is not part of the browser build, but MetaJolie
 * and Inspector use its parser to configure the programs they analyse. This replacement is real
 * code, documented in its own classes.</li>
 * </ul>
 *
 * Every class of these packages that the compiled code refers to must exist here, otherwise the
 * build fails with a missing class; a class nobody refers to does not need a stub. The XML stubs
 * were written for the classes the build reported as missing, and only their signatures matter:
 * their method bodies are not documented one by one.
 *
 * @author Santino Paja
 */
package jolie.compat.shim;
