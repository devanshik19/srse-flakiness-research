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
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DirectoryManagerFactory_createDirectoryManager_0_0_Test {

	private Path tmp;

	public static class NoCtorDM extends DirectoryManagerImpl {
		public NoCtorDM(Path p) throws IOException {
			super(p, true);
		}
	}

	public static abstract class AbstractDM extends DirectoryManagerImpl {
		public AbstractDM(Path p, Boolean r) throws IOException {
			super(p, r);
		}
	}

	public static class IOExDM extends DirectoryManagerImpl {
		public IOExDM(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IOException("io-fail");
		}
	}

	public static class RtExDM extends DirectoryManagerImpl {
		public RtExDM(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IllegalStateException("rt-fail");
		}
	}

	@Before
	public void setUp() throws IOException {
		tmp = Files.createTempDirectory("dmf-test");
	}

	@After
	public void tearDown() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		Files.deleteIfExists(tmp);
	}

	@Test
	public void testSuccessReadOnly() throws IOException {
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(tmp, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		assertTrue(((DirectoryManagerImpl) dm).readOnly);
	}

	@Test
	public void testSuccessWritable() throws IOException {
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(tmp, false);
		assertFalse(((DirectoryManagerImpl) dm).readOnly);
	}

	@Test
	public void testNoSuchMethod() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(NoCtorDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof NoSuchMethodException);
		}
	}

	@Test
	public void testInstantiation() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(AbstractDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof InstantiationException);
		}
	}

	@Test
	public void testIOException() {
		DirectoryManagerFactory.setDirectoryManagerClass(IOExDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (IOException e) {
			assertEquals("io-fail", e.getMessage());
		}
	}

	@Test
	public void testOtherException() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RtExDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
			assertEquals(e.getCause().toString(), e.getMessage());
		}
	}

	@Test(expected = IOException.class)
	public void testReadOnlyMissingDir() throws IOException {
		DirectoryManagerFactory.createDirectoryManager(tmp.resolve("missing"), true);
	}

	@Test
	public void testCreatesDirWhenWritable() throws IOException {
		Path sub = tmp.resolve("sub");
		DirectoryManagerFactory.createDirectoryManager(sub, false);
		assertTrue(Files.isDirectory(sub));
		Files.delete(sub);
	}
}
