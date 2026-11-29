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
import java.nio.file.Paths;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DirectoryManagerFactory_createDirectoryManager_0_0_Test {

	public static class IoThrowingDM extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public IoThrowingDM(Path p, Boolean r) throws IOException {
			throw new IOException("io-fail");
		}
	}

	public static class RtThrowingDM extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public RtThrowingDM(Path p, Boolean r) {
			throw new IllegalStateException("rt-fail");
		}
	}

	public static abstract class AbstractDM extends DirectoryManagerFactoryTest.TestDirectoryManager {
		public AbstractDM(Path p, Boolean r) {
		}
	}

	public static class OkDM extends DirectoryManagerFactoryTest.TestDirectoryManager {
		final Path path;
		final boolean readOnly;

		public OkDM(Path p, Boolean r) {
			this.path = p;
			this.readOnly = r;
		}
	}

	private Class<? extends DirectoryManager> original;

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
	public void testDefaultImplWritable() throws IOException {
		Path tmp = Files.createTempDirectory("dmf-test");
		try {
			Path sub = tmp.resolve("sub");
			DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(sub, false);
			assertFalse(((DirectoryManagerImpl) dm).readOnly);
			assertTrue(Files.isDirectory(sub));
			Files.deleteIfExists(sub);
		} finally {
			Files.deleteIfExists(tmp);
		}
	}

	@Test
	public void testCustomClass() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(OkDM.class);
		Path path = Paths.get("x");
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(path, false);
		assertTrue(dm instanceof OkDM);
		assertEquals(path, ((OkDM) dm).path);
		assertFalse(((OkDM) dm).readOnly);
	}

	@Test(expected = IOException.class)
	public void testDefaultImplIOException() throws IOException {
		DirectoryManagerFactory.createDirectoryManager(
				Paths.get("/nonexisting-directory/123456789/hopefully"), true);
	}

	@Test
	public void testIOExceptionFromConstructor() {
		DirectoryManagerFactory.setDirectoryManagerClass(IoThrowingDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (IOException e) {
			assertEquals("io-fail", e.getMessage());
		}
	}

	@Test
	public void testRuntimeExceptionFromConstructor() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RtThrowingDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Paths.get("x"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
			assertEquals(e.getCause().toString(), e.getMessage());
		}
	}

	@Test
	public void testNoSuchConstructor() throws IOException {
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
