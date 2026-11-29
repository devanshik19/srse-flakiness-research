package org.wikidata.wdtk.util;

/*-
 * #%L
 * Wikidata Toolkit Utilities
 * %%
 * Copyright (C) 2014 - 2026 Wikidata Toolkit Developers
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */

import static org.junit.Assert.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DirectoryManagerFactory_createDirectoryManager_0_0_Test {

	public static class BaseDm implements DirectoryManager {
		public Path path;
		public Boolean ro;
		public DirectoryManager getSubdirectoryManager(String s) { return null; }
		public boolean hasSubdirectory(String s) { return false; }
		public boolean hasFile(String s) { return false; }
		public long createFile(String s, InputStream i) { return 0; }
		public long createFileAtomic(String s, InputStream i) { return 0; }
		public void createFile(String s, String c) { }
		public OutputStream getOutputStreamForFile(String s) { return null; }
		public InputStream getInputStreamForFile(String s, CompressionType c) { return null; }
		public List<String> getSubdirectories(String g) { return null; }
	}

	public static class GoodDm extends BaseDm {
		public GoodDm(Path p, Boolean r) { path = p; ro = r; }
	}

	public static class NoCtorDm extends BaseDm {
		public NoCtorDm() { }
	}

	public static abstract class AbstractDm extends BaseDm {
		public AbstractDm(Path p, Boolean r) { }
	}

	public static class IoDm extends BaseDm {
		public IoDm(Path p, Boolean r) throws IOException { throw new IOException("io"); }
	}

	public static class RtDm extends BaseDm {
		public RtDm(Path p, Boolean r) { throw new IllegalStateException("rt"); }
	}

	private Class<? extends DirectoryManager> saved;

	@Before
	public void setUp() { saved = DirectoryManagerFactory.dmClass; }

	@After
	public void tearDown() { DirectoryManagerFactory.dmClass = saved; }

	@Test
	public void testCustomClassSuccess() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(GoodDm.class);
		Path p = Paths.get("/tmp");
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(p, false);
		assertTrue(dm instanceof GoodDm);
		assertEquals(p, ((GoodDm) dm).path);
		assertFalse(((GoodDm) dm).ro);
		dm = DirectoryManagerFactory.createDirectoryManager(p, true);
		assertTrue(((GoodDm) dm).ro);
	}

	@Test
	public void testDefaultImpl() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		Path p = Files.createTempDirectory("dmf");
		try {
			DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(p, true);
			assertTrue(dm instanceof DirectoryManagerImpl);
			assertEquals(p, ((DirectoryManagerImpl) dm).directory);
			assertTrue(((DirectoryManagerImpl) dm).readOnly);
		} finally {
			Files.deleteIfExists(p);
		}
	}

	@Test
	public void testNoSuchMethod() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(NoCtorDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("/"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof NoSuchMethodException);
		}
	}

	@Test
	public void testInstantiation() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(AbstractDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("/"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof InstantiationException);
		}
	}

	@Test
	public void testIoException() {
		DirectoryManagerFactory.setDirectoryManagerClass(IoDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("/"), true);
			fail();
		} catch (IOException e) {
			assertEquals("io", e.getMessage());
		}
	}

	@Test
	public void testOtherTargetException() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RtDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("/"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
			assertEquals(e.getCause().toString(), e.getMessage());
		}
	}

	@Test(expected = IOException.class)
	public void testDefaultImplIoException() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		DirectoryManagerFactory.createDirectoryManager(
				Paths.get("/nonexisting-directory/123456789/hopefully"), true);
	}
}
