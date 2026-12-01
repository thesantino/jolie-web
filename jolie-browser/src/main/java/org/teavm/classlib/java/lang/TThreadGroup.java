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

package org.teavm.classlib.java.lang;

/**
 * {@code java.lang.ThreadGroup}, which TeaVM's class library lacks, reduced to what Jolie uses.
 * Groups have no effect in the browser: JolieCompatPlugin rewrites the {@code Thread} constructors
 * that take a group into the ones that do not, so no thread ever belongs to a group.
 *
 * @author Santino Paja
 */
public class TThreadGroup {
	/**
	 * Constructor.
	 *
	 * @param name the name of the group, ignored
	 */
	public TThreadGroup( String name ) {}

	/**
	 * Does nothing: on the JVM it interrupts the threads of the group, and here no thread belongs to
	 * one.
	 */
	public void interrupt() {}
}
