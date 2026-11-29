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

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.After;
import org.junit.Test;

public class DirectoryManagerFactory_createDirectoryManager_0_0_Test {

	public static class IOThrowingDM extends DirectoryManagerImpl {
		public IOThrowingDM(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IOException("io-fail");
		}
	}

	public static class RuntimeThrowingDM extends DirectoryManagerImpl {
		public RuntimeThrowingDM(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IllegalStateException("rt-fail");
		}
	}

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

	@After
	public void reset() {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
	}

	@Test
	public void testSuccessExistingReadOnly() throws IOException {
		Path dir = Files.createTempDirectory("dmf");
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(dir, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		assertTrue(((DirectoryManagerImpl) dm).readOnly);
	}

	@Test
	public void testSuccessCreateDirectory() throws IOException {
		Path dir = Files.createTempDirectory("dmf").resolve("sub");
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(dir, false);
		assertNotNull(dm);
		assertTrue(Files.isDirectory(dir));
	}

	@Test(expected = FileNotFoundException.class)
	public void testIOExceptionFromImpl() throws IOException {
		Path dir = Files.createTempDirectory("dmf").resolve("missing");
		DirectoryManagerFactory.createDirectoryManager(dir, true);
	}

	@Test
	public void testIOExceptionCustom() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(IOThrowingDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Files.createTempDirectory("dmf"), true);
			fail();
		} catch (IOException e) {
			assertEquals("io-fail", e.getMessage());
		}
	}

	@Test
	public void testRuntimeExceptionFromConstructor() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RuntimeThrowingDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Files.createTempDirectory("dmf"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
		}
	}

	@Test
	public void testNoSuchMethod() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(NoCtorDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Files.createTempDirectory("dmf"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof NoSuchMethodException);
		}
	}

	@Test
	public void testInstantiationException() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(AbstractDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(Files.createTempDirectory("dmf"), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof InstantiationException);
		}
	}
}
