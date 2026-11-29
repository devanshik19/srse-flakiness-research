package com.hellokaton.blade.options;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class StaticOptions_addStatic_0_0_Test {

    private Set<String> originalDefaults;

    @Before
    public void setUp() {
        originalDefaults = new HashSet<>(StaticOptions.DEFAULT_STATICS);
    }

    @After
    public void tearDown() {
        StaticOptions.DEFAULT_STATICS.clear();
        StaticOptions.DEFAULT_STATICS.addAll(originalDefaults);
    }

    @Test
    public void testAddStaticWithOwnSet() {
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
    }

    @Test
    public void testAddStaticNull() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic(null);
        assertTrue(options.getPaths().contains(null));
    }

    @Test
    public void testAddStaticDefaultPaths() {
        StaticOptions options = StaticOptions.create();
        options.addStatic("/unique-test-path-xyz");
        assertTrue(options.getPaths().contains("/unique-test-path-xyz"));
        assertTrue(options.getPaths().containsAll(originalDefaults));
    }

    @Test(expected = NullPointerException.class)
    public void testAddStaticNullPaths() {
        StaticOptions options = new StaticOptions();
        options.setPaths(null);
        options.addStatic("/x");
    }
}
