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

	public static class IoFailingDm extends DirectoryManagerImpl {
		public IoFailingDm(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IOException("io-fail");
		}
	}

	public static class RuntimeFailingDm extends DirectoryManagerImpl {
		public RuntimeFailingDm(Path p, Boolean r) throws IOException {
			super(p, r);
			throw new IllegalStateException("rt-fail");
		}
	}

	public static abstract class AbstractDm extends DirectoryManagerImpl {
		public AbstractDm(Path p, Boolean r) throws IOException {
			super(p, r);
		}
	}

	public static class NoCtorDm extends DirectoryManagerFactoryTest.TestDirectoryManager {
	}

	private Class<? extends DirectoryManager> original;
	private Path path;

	@Before
	public void setUp() {
		original = DirectoryManagerFactory.dmClass;
		path = Paths.get(System.getProperty("user.dir"));
	}

	@After
	public void tearDown() {
		DirectoryManagerFactory.dmClass = original;
	}

	@Test
	public void testSuccessReadOnly() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(path, true);
		assertTrue(dm instanceof DirectoryManagerImpl);
		assertTrue(((DirectoryManagerImpl) dm).readOnly);
		assertEquals(path, ((DirectoryManagerImpl) dm).directory);
	}

	@Test
	public void testSuccessWritable() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		DirectoryManager dm = DirectoryManagerFactory.createDirectoryManager(path, false);
		assertFalse(((DirectoryManagerImpl) dm).readOnly);
	}

	@Test
	public void testIOExceptionFromRealImpl() {
		DirectoryManagerFactory.setDirectoryManagerClass(DirectoryManagerImpl.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(
					Paths.get("/nonexisting-directory/123456789/hopefully"), true);
			fail();
		} catch (IOException e) {
			// expected
		}
	}

	@Test
	public void testIOExceptionUnwrapped() {
		DirectoryManagerFactory.setDirectoryManagerClass(IoFailingDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(path, true);
			fail();
		} catch (IOException e) {
			assertEquals("io-fail", e.getMessage());
		}
	}

	@Test
	public void testOtherTargetExceptionWrapped() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(RuntimeFailingDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(path, true);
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
			DirectoryManagerFactory.createDirectoryManager(path, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof NoSuchMethodException);
		}
	}

	@Test
	public void testInstantiationException() throws IOException {
		DirectoryManagerFactory.setDirectoryManagerClass(AbstractDm.class);
		try {
			DirectoryManagerFactory.createDirectoryManager(path, true);
			fail();
		} catch (RuntimeException e) {
			assertTrue(e.getCause() instanceof InstantiationException);
		}
	}
}
