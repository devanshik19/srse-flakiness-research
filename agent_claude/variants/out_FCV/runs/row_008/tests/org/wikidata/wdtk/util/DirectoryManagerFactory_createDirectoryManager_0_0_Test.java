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

	public static class IOFailDM extends DirectoryManagerImpl {
		public IOFailDM(Path p, Boolean r) throws IOException {
			super(fail(), r);
		}
		static Path fail() throws IOException {
			throw new IOException("io fail");
		}
	}

	public static class RuntimeFailDM extends DirectoryManagerImpl {
		public RuntimeFailDM(Path p, Boolean r) throws IOException {
			super(fail(), r);
		}
		static Path fail() {
			throw new IllegalStateException("rt fail");
		}
	}

	public static class NoCtorDM extends DirectoryManagerImpl {
		public NoCtorDM(String s) throws IOException {
			super(null, true);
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
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		tmp = Files.createTempDirectory("dmf-test");
	}

	@After
	public void tearDown() throws IOException {
		DirectoryManagerFactory.dmClass = original;
		Files.deleteIfExists(tmp);
	}

	@Test
	public void testSuccess() throws IOException {
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(tmp, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		assertEquals(tmp.toString(), dm.toString());
	}

	@Test
	public void testSuccessNotReadOnly() throws IOException {
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(tmp, false);
		assertNotNull(dm);
	}

	@Test(expected = IOException.class)
	public void testIOExceptionFromImpl() throws IOException {
		DirectoryManagerFactory.createDirectoryManager(tmp.resolve("nonexistent"), true);
	}

	@Test
	public void testIOExceptionPropagated() {
		DirectoryManagerFactory.setDirectoryManagerClass(IOFailDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (IOException e) {
			assertEquals("io fail", e.getMessage());
		}
	}

	@Test
	public void testRuntimeExceptionWrapped() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RuntimeFailDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
		}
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
}
