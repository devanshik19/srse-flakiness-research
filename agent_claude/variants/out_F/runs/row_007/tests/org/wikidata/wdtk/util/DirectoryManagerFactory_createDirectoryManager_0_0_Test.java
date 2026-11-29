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
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DirectoryManagerFactory_createDirectoryManager_0_0_Test {

	public static class OkManager extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public final Path path;
		public final Boolean readOnly;
		public OkManager(Path path, Boolean readOnly) {
			this.path = path;
			this.readOnly = readOnly;
		}
	}

	public static abstract class AbstractManager extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public AbstractManager(Path path, Boolean readOnly) {
		}
	}

	public static class IoManager extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public IoManager(Path path, Boolean readOnly) throws IOException {
			throw new IOException("io-fail");
		}
	}

	public static class RtManager extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public RtManager(Path path, Boolean readOnly) {
			throw new IllegalStateException("rt-fail");
		}
	}

	private Class<? extends DirectoryManager> saved;

	@Before
	public void setUp() {
		saved = DirectoryManagerFactory.dmClass;
	}

	@After
	public void tearDown() {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
	}

	@Test
	public void testSuccessCustom() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(OkManager.class);
		Path p = Paths.get("x");
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(p, false);
		assertTrue(dm instanceof OkManager);
		assertEquals(p, ((OkManager) dm).path);
		assertFalse(((OkManager) dm).readOnly);
	}

	@Test
	public void testSuccessDefault() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		Path p = Paths.get(System.getProperty("user.dir"));
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(p, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		assertTrue(((DirectoryManagerImpl) dm).readOnly);
	}

	@Test
	public void testNoSuchMethod() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerFactoryTest.TestDirectoryManager.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof NoSuchMethodException);
		}
	}

	@Test
	public void testInstantiation() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(AbstractManager.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof InstantiationException);
		}
	}

	@Test
	public void testIoException() {
		DirectoryManagerFactory.setDirectoryManagerClass(IoManager.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (IOException e) {
			assertEquals("io-fail", e.getMessage());
		}
	}

	@Test
	public void testRuntimeFromConstructor() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RtManager.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
			assertEquals(e.getCause().toString(), e.getMessage());
		}
	}

	@Test(expected = IOException.class)
	public void testDefaultIoException() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		DirectoryManagerFactory.createDirectoryManager(
				Paths.get("/nonexisting-directory/123456789/hopefully"), true);
	}
}
