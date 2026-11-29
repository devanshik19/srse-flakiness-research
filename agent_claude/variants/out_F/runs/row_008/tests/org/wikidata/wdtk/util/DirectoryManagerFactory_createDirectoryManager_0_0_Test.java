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

	private Class<? extends DirectoryManager> saved;
	private Path tmp;

	public static class IOExDM extends DirectoryManagerImpl {
		public IOExDM(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IOException("io failure");
		}
	}

	public static class RtExDM extends DirectoryManagerImpl {
		public RtExDM(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IllegalStateException("rt failure");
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

	public static class PrivateCtorDM extends DirectoryManagerImpl {
		private PrivateCtorDM(Path p, Boolean r) throws IOException {
			super(p, r);
		}
	}

	@Before
	public void setUp() throws IOException {
		saved = DirectoryManagerFactory.dmClass;
		tmp = Files.createTempDirectory("dmftest");
	}

	@After
	public void tearDown() throws IOException {
		DirectoryManagerFactory.dmClass = saved;
		Files.deleteIfExists(tmp);
	}

	@Test
	public void testDefaultCreatesImpl() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(tmp, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		dm = DirectoryManagerFactory.createDirectoryManager(tmp, false);
		assertTrue(dm instanceof DirectoryManagerImpl);
	}

	@Test
	public void testReadOnlyNonExistingThrowsIOException() {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp.resolve("nonexisting"), true);
			fail();
		} catch (IOException e) {
			// expected
		}
	}

	@Test
	public void testIOExceptionRethrown() {
		DirectoryManagerFactory.setDirectoryManagerClass(IOExDM.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp, true);
			fail();
		} catch (IOException e) {
			assertEquals("io failure", e.getMessage());
		}
	}

	@Test
	public void testRuntimeExceptionWrapped() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RtExDM.class);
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
	public void testPrivateConstructor() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(PrivateCtorDM.class);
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
