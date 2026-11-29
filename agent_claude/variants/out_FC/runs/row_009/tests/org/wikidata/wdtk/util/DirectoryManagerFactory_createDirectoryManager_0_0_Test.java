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
import java.nio.file.Path;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class DirectoryManagerFactory_createDirectoryManager_0_0_Test {

	@Rule
	public TemporaryFolder tmp = new TemporaryFolder();

	private Class<? extends DirectoryManager> original;

	public static abstract class AbstractDm extends DirectoryManagerImpl {
		public AbstractDm(Path p, Boolean r) throws IOException {
			super(p, r);
		}
	}

	public static class NoCtorDm extends DirectoryManagerImpl {
		public NoCtorDm(Path p) throws IOException {
			super(p, true);
		}
	}

	public static class IoDm extends DirectoryManagerImpl {
		public IoDm(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IOException("io");
		}
	}

	public static class RtDm extends DirectoryManagerImpl {
		public RtDm(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IllegalStateException("rt");
		}
	}

	@Before
	public void setUp() {
		original = DirectoryManagerFactory.dmClass;
	}

	@After
	public void tearDown() {
		DirectoryManagerFactory.dmClass = original;
	}

	@Test
	public void testDefaultCreatesExisting() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		Path p = tmp.getRoot().toPath();
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(p, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		assertEquals(p, ((DirectoryManagerImpl) dm).directory);
		assertTrue(((DirectoryManagerImpl) dm).readOnly);
	}

	@Test
	public void testDefaultCreatesNewDir() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		Path p = tmp.getRoot().toPath().resolve("sub");
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(p, false);
		assertFalse(((DirectoryManagerImpl) dm).readOnly);
		assertTrue(p.toFile().isDirectory());
	}

	@Test(expected = FileNotFoundException.class)
	public void testReadOnlyMissingDirThrowsIOException() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		DirectoryManagerFactory.createDirectoryManager(
				tmp.getRoot().toPath().resolve("missing"), true);
	}

	@Test
	public void testIOExceptionUnwrapped() {
		DirectoryManagerFactory.setDirectoryManagerClass(IoDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp.getRoot().toPath(), true);
			fail();
		} catch (IOException e) {
			assertEquals("io", e.getMessage());
		}
	}

	@Test
	public void testRuntimeTargetExceptionWrapped() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RtDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp.getRoot().toPath(), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof IllegalStateException);
			assertEquals(e.getCause().toString(), e.getMessage());
		}
	}

	@Test
	public void testNoSuchMethod() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(NoCtorDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp.getRoot().toPath(), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof NoSuchMethodException);
		}
	}

	@Test
	public void testInstantiationException() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(AbstractDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(tmp.getRoot().toPath(), true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof InstantiationException);
		}
	}
}
