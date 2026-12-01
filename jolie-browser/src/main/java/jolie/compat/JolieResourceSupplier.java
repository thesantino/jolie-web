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

import org.teavm.classlib.ResourceSupplier;
import org.teavm.classlib.ResourceSupplierContext;

/**
 * Lists the classpath resources that TeaVM embeds in the compiled JavaScript, so that
 * {@code ClassLoader.getResourceAsStream} finds them at run time. There is no classpath in the
 * browser: a resource that is not listed here is not available, and code reading it gets
 * {@code null}.
 *
 * Registered through {@code META-INF/services/org.teavm.classlib.ResourceSupplier}.
 *
 * @author Santino Paja
 */
public class JolieResourceSupplier implements ResourceSupplier {
	/**
	 * Returns the resources to embed, by their path in the classpath.
	 *
	 * @param context the build context
	 * @return the paths of the resources to embed
	 */
	@Override
	public String[] supplyResources( ResourceSupplierContext context ) {
		return new String[] {
			// From the http extension, read by HttpProtocolConstants
			"http-content-type-charset.txt",
			// The built-in MIME table of the activation library, read by FileService (getMimeType)
			"META-INF/mimetypes.default"
		};
	}
}
