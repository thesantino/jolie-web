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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import org.teavm.classlib.ReflectionContext;
import org.teavm.classlib.ReflectionSupplier;
import org.teavm.model.AccessLevel;
import org.teavm.model.ClassReader;
import org.teavm.model.ClassReaderSource;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodReader;

/**
 * Tells TeaVM which methods must be reachable through reflection at run time.
 *
 * TeaVM supports {@code Class.getMethods} and {@code Method.invoke} only for the methods a
 * ReflectionSupplier declares at build time, since it keeps no metadata for the others. Jolie needs
 * reflection for Java services: {@code JavaService} finds the operations of a service among the
 * public methods of its class and calls them with {@code Method.invoke}, and it converts values
 * with the methods of {@code Value}, {@code JavaServiceHelpers} and the ValueConverter classes.
 *
 * The public methods (constructors excluded) of these classes are declared:
 * <ul>
 * <li>every subclass of {@code JavaService}, but not {@code JavaService} itself, whose own methods
 * are not operations;</li>
 * <li>every class implementing {@code JavaService.ValueConverter} directly, or through a
 * superclass;</li>
 * <li>{@code Value} and {@code JavaServiceHelpers}.</li>
 * </ul>
 * Limiting reflection to these classes keeps the metadata, and so the size of the output, small.
 *
 * Registered through {@code META-INF/services/org.teavm.classlib.ReflectionSupplier}.
 *
 * @author Santino Paja
 */
public class JolieReflectionSupplier implements ReflectionSupplier {
	/**
	 * Returns the methods of a class to make accessible through reflection.
	 *
	 * @param ctx the build context
	 * @param className the class TeaVM asks about
	 * @return the public methods of the class if it is one of those listed above, otherwise none
	 */
	@Override
	public Collection< MethodDescriptor > getAccessibleMethods( ReflectionContext ctx, String className ) {
		ClassReaderSource src = ctx.getClassSource();
		if( !reflectable( src, className ) ) {
			return Collections.emptyList();
		}
		ClassReader cls = src.get( className );
		List< MethodDescriptor > result = new ArrayList<>();
		if( cls != null ) {
			for( MethodReader m : cls.getMethods() ) {
				// Names starting with "<" are constructors and static initialisers
				if( !m.getName().startsWith( "<" ) && m.getLevel() == AccessLevel.PUBLIC ) {
					result.add( m.getDescriptor() );
				}
			}
		}
		return result;
	}

	private static boolean reflectable( ClassReaderSource src, String name ) {
		if( name.equals( "jolie.runtime.embedding.JavaServiceHelpers" ) || name.equals( "jolie.runtime.Value" ) ) {
			return true;
		}
		if( name.equals( "jolie.runtime.JavaService" ) ) {
			return false;
		}
		return extendsJavaService( src, name ) || implementsConverter( src, name );
	}

	/*
	 * Returns true if JavaService is among the superclasses of the class.
	 */
	private static boolean extendsJavaService( ClassReaderSource src, String name ) {
		String c = name;
		while( c != null ) {
			ClassReader r = src.get( c );
			if( r == null ) {
				return false;
			}
			c = r.getParent();
			if( "jolie.runtime.JavaService".equals( c ) ) {
				return true;
			}
		}
		return false;
	}

	/*
	 * Returns true if the class, or one of its superclasses, lists JavaService.ValueConverter among its
	 * interfaces. An interface that extends ValueConverter is not followed.
	 */
	private static boolean implementsConverter( ClassReaderSource src, String name ) {
		String c = name;
		while( c != null ) {
			ClassReader r = src.get( c );
			if( r == null ) {
				return false;
			}
			if( r.getInterfaces().contains( "jolie.runtime.JavaService$ValueConverter" ) ) {
				return true;
			}
			c = r.getParent();
		}
		return false;
	}
}
