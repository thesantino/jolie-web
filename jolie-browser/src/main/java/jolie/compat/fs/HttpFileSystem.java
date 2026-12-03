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

package jolie.compat.fs;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import org.teavm.jso.JSBody;
import org.teavm.runtime.fs.VirtualFile;
import org.teavm.runtime.fs.VirtualFileAccessor;
import org.teavm.runtime.fs.VirtualFileSystem;
import org.teavm.runtime.fs.memory.InMemoryVirtualFileSystem;

/**
 * The file system of a worker: TeaVM's in-memory file system, filled on demand from the web server
 * and backed by the persistent storage of the browser. It is installed with
 * {@code VirtualFileSystemProvider.setInstance}, so {@code java.io.File}, the file streams and
 * {@code java.nio.file.Files} all use it.
 *
 * Reading: a path that is not in memory is requested once from the web server, relative to the
 * folder worker.js is served from, with a synchronous XMLHttpRequest (which workers allow). A file
 * that is found is stored in memory; a redirect to a URL ending in "/" means a directory; a path
 * the server does not have is remembered, so that it is not requested again. A request that fails
 * for any other reason (network error, server error) is not remembered, and is repeated at the next
 * access.
 *
 * Persistence: before a program starts, worker.js loads the persistent storage (OPFS) into memory
 * through {@link #preloadFile} and {@link #preloadDirectory}. Every change a program makes (a
 * written file when it is flushed or closed, a new file or directory, a deletion, a rename) is
 * passed to {@code self.jolieFs} in worker.js, which copies it to OPFS in the background. Files
 * fetched from the server and the program file itself are not persisted, and neither are file
 * attributes (modification time, read-only flag).
 *
 * Thread safety: TeaVM runs all Java threads on the single JavaScript thread of the worker,
 * switching between them only where a thread blocks (sleep, wait, contended monitors). No method of
 * this class blocks, so each file system operation runs without interruption; the methods that
 * update the lookup cache are synchronized nonetheless, so that this does not depend on that
 * detail.
 *
 * @author Santino Paja
 */
public final class HttpFileSystem implements VirtualFileSystem {
	private final InMemoryVirtualFileSystem memory = new InMemoryVirtualFileSystem();

	/*
	 * Paths already requested from the server that do not need to be requested again: those that were
	 * found (they are in memory now) and those the server does not have.
	 */
	private final Set< String > looked = new HashSet<>();

	/**
	 * Creates an empty file system, with "/" as its working directory.
	 */
	public HttpFileSystem() {
		memory.setUserDir( "/" );
	}

	@Override
	public String getUserDir() {
		return memory.getUserDir();
	}

	/**
	 * Returns the file at the given path, requesting it from the server first if it is not in memory
	 * yet. The returned file persists every change made through it.
	 *
	 * @param path the path of the file, absolute or relative to the working directory
	 * @return the file, which may not exist
	 */
	@Override
	public VirtualFile getFile( String path ) {
		String p = absolute( path );
		load( p );
		return new TrackedFile( p, memory.getFile( p ) );
	}

	@Override
	public boolean isWindows() {
		return false;
	}

	@Override
	public boolean isCaseSensitive() {
		return true;
	}

	@Override
	public String canonicalize( String path ) {
		return memory.canonicalize( path );
	}

	@Override
	public String[] getRoots() {
		return memory.getRoots();
	}

	/**
	 * Writes a file into memory, replacing its previous content. Used by JolieJS for the program being
	 * started; the file is not persisted.
	 *
	 * @param path the path of the file
	 * @param data the content of the file
	 * @throws IOException if the file could not be written
	 */
	public synchronized void writeFile( String path, byte[] data )
		throws IOException {
		String p = absolute( path );
		looked.add( p );
		store( p, data );
	}

	/**
	 * Loads a file from the persistent storage into memory, before the program starts.
	 *
	 * @param path the path of the file
	 * @param binary the content of the file, one character per byte
	 * @throws IOException if the file could not be written
	 */
	public synchronized void preloadFile( String path, String binary )
		throws IOException {
		String p = absolute( path );
		looked.add( p );
		store( p, bytes( binary, 0 ) );
	}

	/**
	 * Loads a directory from the persistent storage into memory, before the program starts.
	 *
	 * @param path the path of the directory
	 */
	public synchronized void preloadDirectory( String path ) {
		String p = absolute( path );
		looked.add( p );
		mkdirs( p );
	}

	/*
	 * Returns the absolute, normalised form of a path: a single leading "/", no empty or "." segments,
	 * ".." resolved. Jolie produces paths such as "//mymath.ol" (a name resolved against "/"), which
	 * the in-memory file system would not treat as "/mymath.ol".
	 */
	private String absolute( String path ) {
		String c = memory.canonicalize( path );
		if( c == null ) {
			c = path;
		}
		Deque< String > parts = new ArrayDeque<>();
		for( String part : c.split( "/" ) ) {
			if( part.isEmpty() || part.equals( "." ) ) {
				continue;
			}
			if( part.equals( ".." ) ) {
				if( !parts.isEmpty() ) {
					parts.removeLast();
				}
			} else {
				parts.addLast( part );
			}
		}
		return "/" + String.join( "/", parts );
	}

	/**
	 * Sets the working directory, against which relative paths are resolved. A program run as a process
	 * (JolieJS.exec) gets the directory it was started in.
	 *
	 * @param dir an absolute path
	 */
	public void setUserDir( String dir ) {
		memory.setUserDir( dir );
	}

	private static String child( String dir, String name ) {
		return dir.equals( "/" ) ? "/" + name : dir + "/" + name;
	}

	/*
	 * Brings a path from the server into memory, unless it is already there or the server is known not
	 * to have it.
	 */
	private synchronized void load( String p ) {
		if( p.equals( "/" ) || memory.getFile( p ).exists() || !looked.add( p ) ) {
			return;
		}
		String answer = fetch( p );
		if( answer == null ) {
			// Not on the server: stays in looked, so it is not requested again
			return;
		}
		if( answer.equals( "E" ) ) {
			// The request failed: forget it, so that the next access tries again
			looked.remove( p );
			return;
		}
		try {
			if( answer.startsWith( "D" ) ) {
				mkdirs( p );
			} else {
				store( p, bytes( answer, 1 ) );
			}
		} catch( IOException e ) {
			// It could not be stored: the program sees it as missing
		}
	}

	/*
	 * Writes a file into memory, creating its parent directories. Nothing is persisted: the methods
	 * below work on the in-memory file system directly, not through TrackedFile.
	 */
	private void store( String p, byte[] data )
		throws IOException {
		int slash = p.lastIndexOf( '/' );
		String parent = slash <= 0 ? "/" : p.substring( 0, slash );
		mkdirs( parent );
		VirtualFile file = memory.getFile( p );
		if( !file.exists() ) {
			memory.getFile( parent ).createFile( p.substring( slash + 1 ) );
			file = memory.getFile( p );
		}
		VirtualFileAccessor out = file.createAccessor( false, true, false );
		if( out == null ) {
			throw new IOException( "Cannot write " + p );
		}
		try {
			out.resize( 0 );
			out.write( data, 0, data.length );
			out.flush();
		} finally {
			out.close();
		}
	}

	private void mkdirs( String dir ) {
		String current = "";
		for( String part : dir.split( "/" ) ) {
			if( part.isEmpty() ) {
				continue;
			}
			String parent = current.isEmpty() ? "/" : current;
			current = current + "/" + part;
			if( !memory.getFile( current ).exists() ) {
				memory.getFile( parent ).createDirectory( part );
			}
		}
	}

	private byte[] readAll( String p )
		throws IOException {
		VirtualFileAccessor in = memory.getFile( p ).createAccessor( true, false, false );
		if( in == null ) {
			throw new IOException( "Cannot read " + p );
		}
		try {
			byte[] data = new byte[ in.size() ];
			in.seek( 0 );
			int off = 0;
			while( off < data.length ) {
				int n = in.read( data, off, data.length - off );
				if( n <= 0 ) {
					break;
				}
				off += n;
			}
			return data;
		} finally {
			in.close();
		}
	}

	/*
	 * Copies the current content of a file to the persistent storage.
	 */
	private void persistFile( String p ) {
		try {
			jsWrite( p, binary( readAll( p ) ) );
		} catch( IOException e ) {
			// The file is still in memory; only its persistent copy is missing
		}
	}

	/*
	 * Copies a file, or a directory with all its content, to the persistent storage. Used after a
	 * rename, which moves a whole tree.
	 */
	private void persistTree( String p ) {
		VirtualFile f = memory.getFile( p );
		if( f.isDirectory() ) {
			jsMkdir( p );
			String[] names = f.listFiles();
			if( names != null ) {
				for( String name : names ) {
					persistTree( child( p, name ) );
				}
			}
		} else if( f.isFile() ) {
			persistFile( p );
		}
	}

	/*
	 * A file as programs see it: the in-memory file, with every change also passed to the persistent
	 * storage. Attribute changes (setLastModified, setReadOnly) only affect the in-memory file, since
	 * OPFS cannot store them.
	 */
	private final class TrackedFile implements VirtualFile {
		private final String path;
		private final VirtualFile inner;

		TrackedFile( String path, VirtualFile inner ) {
			this.path = path;
			this.inner = inner;
		}

		@Override
		public String getName() {
			return inner.getName();
		}

		@Override
		public boolean isDirectory() {
			return inner.isDirectory();
		}

		@Override
		public boolean isFile() {
			return inner.isFile();
		}

		@Override
		public String[] listFiles() {
			return inner.listFiles();
		}

		@Override
		public VirtualFileAccessor createAccessor( boolean readable, boolean writable, boolean append ) {
			VirtualFileAccessor accessor = inner.createAccessor( readable, writable, append );
			return accessor != null && writable ? new TrackedAccessor( path, accessor ) : accessor;
		}

		@Override
		public boolean createFile( String fileName )
			throws IOException {
			boolean created = inner.createFile( fileName );
			if( created ) {
				jsWrite( child( path, fileName ), "" );
			}
			return created;
		}

		@Override
		public boolean createDirectory( String fileName ) {
			boolean created = inner.createDirectory( fileName );
			if( created ) {
				jsMkdir( child( path, fileName ) );
			}
			return created;
		}

		@Override
		public boolean delete() {
			boolean deleted = inner.delete();
			if( deleted ) {
				jsRemove( path );
			}
			return deleted;
		}

		/*
		 * Moves a file or directory here (a rename). The persistent copy at the old path is removed and the
		 * whole tree is persisted again at the new one.
		 */
		@Override
		public boolean adopt( VirtualFile file, String fileName ) {
			String oldPath = file instanceof TrackedFile ? ((TrackedFile) file).path : null;
			VirtualFile source = file instanceof TrackedFile ? ((TrackedFile) file).inner : file;
			boolean moved = inner.adopt( source, fileName );
			if( moved ) {
				if( oldPath != null ) {
					jsRemove( oldPath );
				}
				persistTree( child( path, fileName ) );
			}
			return moved;
		}

		@Override
		public boolean canRead() {
			return inner.canRead();
		}

		@Override
		public boolean canWrite() {
			return inner.canWrite();
		}

		@Override
		public long lastModified() {
			return inner.lastModified();
		}

		@Override
		public boolean setLastModified( long lastModified ) {
			return inner.setLastModified( lastModified );
		}

		@Override
		public boolean setReadOnly( boolean readOnly ) {
			return inner.setReadOnly( readOnly );
		}

		@Override
		public int length() {
			return inner.length();
		}
	}

	/*
	 * Write access to a file. Changes are persisted when the accessor is flushed or closed, rather than
	 * at every write, so that a file written in many small pieces is copied once.
	 */
	private final class TrackedAccessor implements VirtualFileAccessor {
		private final String path;
		private final VirtualFileAccessor inner;
		private boolean dirty;

		TrackedAccessor( String path, VirtualFileAccessor inner ) {
			this.path = path;
			this.inner = inner;
		}

		@Override
		public int read( byte[] buffer, int offset, int limit )
			throws IOException {
			return inner.read( buffer, offset, limit );
		}

		@Override
		public void write( byte[] buffer, int offset, int limit )
			throws IOException {
			inner.write( buffer, offset, limit );
			dirty = true;
		}

		@Override
		public int tell()
			throws IOException {
			return inner.tell();
		}

		@Override
		public void seek( int target )
			throws IOException {
			inner.seek( target );
		}

		@Override
		public void skip( int amount )
			throws IOException {
			inner.skip( amount );
		}

		@Override
		public int size()
			throws IOException {
			return inner.size();
		}

		@Override
		public void resize( int size )
			throws IOException {
			inner.resize( size );
			dirty = true;
		}

		/*
		 * The data is already in memory when write returns, so it is persisted even if flushing or closing
		 * the in-memory accessor fails.
		 */
		@Override
		public void flush()
			throws IOException {
			try {
				inner.flush();
			} finally {
				persistIfDirty();
			}
		}

		@Override
		public void close()
			throws IOException {
			try {
				inner.close();
			} finally {
				persistIfDirty();
			}
		}

		private void persistIfDirty() {
			if( dirty ) {
				dirty = false;
				persistFile( path );
			}
		}
	}

	/*
	 * Converts a binary string (one character per byte, as XMLHttpRequest and worker.js produce) to
	 * bytes, starting at the given offset.
	 */
	private static byte[] bytes( String s, int offset ) {
		byte[] b = new byte[ s.length() - offset ];
		for( int i = 0; i < b.length; i++ ) {
			b[ i ] = (byte) s.charAt( offset + i );
		}
		return b;
	}

	/*
	 * Converts bytes to a binary string, one character per byte.
	 */
	private static String binary( byte[] b ) {
		char[] c = new char[ b.length ];
		for( int i = 0; i < b.length; i++ ) {
			c[ i ] = (char) (b[ i ] & 0xff);
		}
		return new String( c );
	}

	/*
	 * Requests a path from the web server with a synchronous GET, relative to the folder of worker.js.
	 * The answer is "D" for a directory, "F" followed by the content (one character per byte) for a
	 * file, null if the server does not have the path (a 4xx status), "E" if the request failed
	 * (network error, 5xx status), in which case it may succeed later.
	 */
	@JSBody( params = "path", script = ""
		+ "var rel = path.replace(/^\\/+/, '');"
		+ "if (rel === '') return 'D';"
		+ "var x = new XMLHttpRequest();"
		+ "try {"
		+ "  x.open('GET', new URL(rel, self.location.href).href, false);"
		+ "  x.overrideMimeType('text/plain; charset=x-user-defined');"
		+ "  x.send();"
		+ "} catch (e) { return 'E'; }"
		+ "if (x.status >= 400 && x.status < 500) return null;"
		+ "if (x.status < 200 || x.status >= 300) return 'E';"
		+ "if (x.responseURL && x.responseURL.charAt(x.responseURL.length - 1) === '/') return 'D';"
		+ "return 'F' + x.responseText;" )
	private static native String fetch( String path );

	@JSBody( params = { "path", "data" }, script = "if (self.jolieFs) self.jolieFs.write(path, data);" )
	private static native void jsWrite( String path, String data );

	@JSBody( params = "path", script = "if (self.jolieFs) self.jolieFs.mkdir(path);" )
	private static native void jsMkdir( String path );

	@JSBody( params = "path", script = "if (self.jolieFs) self.jolieFs.remove(path);" )
	private static native void jsRemove( String path );
}
