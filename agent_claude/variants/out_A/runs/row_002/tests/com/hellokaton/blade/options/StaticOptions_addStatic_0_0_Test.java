package com.hellokaton.blade.options;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class StaticOptions_addStatic_0_0_Test {

    private Set<String> backup;

    @Before
    public void setUp() {
        backup = new HashSet<>(StaticOptions.DEFAULT_STATICS);
    }

    @After
    public void tearDown() {
        StaticOptions.DEFAULT_STATICS.clear();
        StaticOptions.DEFAULT_STATICS.addAll(backup);
    }

    @Test
    public void testAddStaticReturnsSameInstanceAndAddsPath() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        StaticOptions result = options.addStatic("/assets");
        assertSame(options, result);
        assertEquals(1, options.getPaths().size());
        assertTrue(options.getPaths().contains("/assets"));
    }

    @Test
    public void testAddStaticDuplicate() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic("/a").addStatic("/a").addStatic("/b");
        assertEquals(2, options.getPaths().size());
        assertTrue(options.getPaths().contains("/b"));
    }

    @Test
    public void testAddStaticToDefaultPaths() {
        StaticOptions options = new StaticOptions();
        int before = options.getPaths().size();
        options.addStatic("/custom-unique-path");
        assertEquals(before + 1, options.getPaths().size());
        assertTrue(options.getPaths().contains("/custom-unique-path"));
        assertTrue(options.getPaths().contains("/static"));
    }

    @Test
    public void testAddStaticNull() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        assertSame(options, options.addStatic(null));
        assertTrue(options.getPaths().contains(null));
    }
}
