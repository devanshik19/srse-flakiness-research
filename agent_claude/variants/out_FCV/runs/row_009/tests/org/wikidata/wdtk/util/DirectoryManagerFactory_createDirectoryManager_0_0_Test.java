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

	private Class<? extends DirectoryManager> original;

	public static class ThrowingRuntimeDM extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public ThrowingRuntimeDM(Path p, Boolean b) {
			throw new IllegalStateException("boom");
		}
	}

	public static class ThrowingIODM extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public ThrowingIODM(Path p, Boolean b) throws IOException {
			throw new IOException("io boom");
		}
	}

	public static abstract class AbstractDM extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public AbstractDM(Path p, Boolean b) {
		}
	}

	public static class GoodDM extends DirectoryManagerFactoryTest.TestDirectoryManager {
		final Path p;
		final Boolean b;
		public GoodDM(Path p, Boolean b) {
			this.p = p;
			this.b = b;
		}
	}

	@Before
	public void setUp() {
		original = DirectoryManagerFactory.dmClass;
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
	}

	@After
	public void tearDown() {
		DirectoryManagerFactory.dmClass = original;
	}

	@Test
	public void testDefaultImpl() throws IOException {
		Path path = Paths.get(System.getProperty("user.dir"));
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(path, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		assertTrue(((DirectoryManagerImpl) dm).readOnly);
		assertEquals(path, ((DirectoryManagerImpl) dm).directory);
	}

	@Test
	public void testCustomClass() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(GoodDM.class);
		Path path = Paths.get("x");
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(path, false);
		assertTrue(dm instanceof GoodDM);
		assertEquals(path, ((GoodDM) dm).p);
		assertFalse(((GoodDM) dm).b);
	}

	@Test(expected = IOException.class)
	public void testIOExceptionFromImpl() throws IOException {
		DirectoryManagerFactory.createDirectoryManager(
				Paths.get("/nonexisting-directory/123456789/hopefully"), true);
	}

	@Test
	public void testIOExceptionRethrown() {
		DirectoryManagerFactory.setDirectoryManagerClass(ThrowingIODM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (IOException e) {
			assertEquals("io boom", e.getMessage());
		}
	}

	@Test
	public void testRuntimeExceptionWrapped() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(ThrowingRuntimeDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
			assertEquals("boom", e.getCause().getMessage());
		}
	}

	@Test
	public void testNoConstructor() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerFactoryTest.TestDirectoryManager.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof NoSuchMethodException);
		}
	}

	@Test
	public void testAbstractClass() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(AbstractDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof InstantiationException);
		}
	}
}
