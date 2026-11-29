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

	public static class ThrowingRuntimeDM extends DirectoryManagerImpl {
		public ThrowingRuntimeDM(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IllegalStateException("boom");
		}
	}

	public static class ThrowingIoDM extends DirectoryManagerImpl {
		public ThrowingIoDM(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IOException("io-boom");
		}
	}

	public static abstract class AbstractDM extends DirectoryManagerImpl {
		public AbstractDM(Path p, Boolean r) throws IOException {
			super(p, r);
		}
	}

	private Class<? extends DirectoryManager> original;
	private Path tmp;

	@Before
	public void setUp() throws IOException {
		original = DirectoryManagerFactory.dmClass;
		tmp = Files.createTempDirectory("dmf-test");
	}

	@After
	public void tearDown() throws IOException {
		DirectoryManagerFactory.dmClass = original;
		Files.deleteIfExists(tmp.resolve("sub"));
		Files.deleteIfExists(tmp);
	}

	@Test
	public void testDefaultReadOnly() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(tmp, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		assertTrue(((DirectoryManagerImpl) dm).readOnly);
		assertEquals(tmp, ((DirectoryManagerImpl) dm).directory);
	}

	@Test
	public void testCreatesDirectoryWhenWritable() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		Path sub = tmp.resolve("sub");
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(sub, false);
		assertFalse(((DirectoryManagerImpl) dm).readOnly);
		assertTrue(Files.isDirectory(sub));
	}

	@Test(expected = IOException.class)
	public void testIoExceptionReadOnlyMissing() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		DirectoryManagerFactory.createDirectoryManager(tmp.resolve("missing"), true);
	}

	@Test
	public void testIoExceptionFromConstructor() {
		DirectoryManagerFactory.setDirectoryManagerClass(ThrowingIoDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (IOException e) {
			assertEquals("io-boom", e.getMessage());
		}
	}

	@Test
	public void testRuntimeExceptionFromConstructor() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(ThrowingRuntimeDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
		}
	}

	@Test
	public void testNoSuchConstructor() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(
				DirectoryManagerFactoryTest.TestDirectoryManager.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof NoSuchMethodException);
		}
	}

	@Test
	public void testAbstractClass() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(AbstractDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof InstantiationException);
		}
	}
}
