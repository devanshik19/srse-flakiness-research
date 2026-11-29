package com.hellokaton.blade.options;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class StaticOptions_addStatic_0_0_Test {

    private Set<String> savedDefaults;

    @Before
    public void setUp() {
        savedDefaults = new HashSet<>(StaticOptions.DEFAULT_STATICS);
    }

    @After
    public void tearDown() {
        StaticOptions.DEFAULT_STATICS.clear();
        StaticOptions.DEFAULT_STATICS.addAll(savedDefaults);
    }

    @Test
    public void testAddStaticReturnsSameInstanceAndAdds() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        StaticOptions result = options.addStatic("/assets");
        assertSame(options, result);
        assertTrue(options.getPaths().contains("/assets"));
        assertEquals(1, options.getPaths().size());
    }

    @Test
    public void testAddStaticChaining() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic("/a").addStatic("/b").addStatic("/a");
        assertEquals(2, options.getPaths().size());
        assertTrue(options.getPaths().contains("/a"));
        assertTrue(options.getPaths().contains("/b"));
    }

    @Test
    public void testAddStaticNull() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic(null);
        assertTrue(options.getPaths().contains(null));
    }

    @Test
    public void testAddStaticOnDefaultPaths() {
        StaticOptions options = new StaticOptions();
        options.addStatic("/uploads_test_path");
        assertTrue(options.getPaths().contains("/uploads_test_path"));
        assertTrue(options.getPaths().contains("/static"));
        assertEquals(StaticOptions.DEFAULT_CACHE_SECONDS, options.getCacheSeconds());
    }
}
