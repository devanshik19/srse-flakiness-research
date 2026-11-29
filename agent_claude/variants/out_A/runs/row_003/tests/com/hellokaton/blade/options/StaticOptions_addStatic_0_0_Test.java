package com.hellokaton.blade.options;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class StaticOptions_addStatic_0_0_Test {

    private Set<String> snapshot;

    @Before
    public void setUp() {
        snapshot = new HashSet<>(StaticOptions.DEFAULT_STATICS);
    }

    @After
    public void tearDown() {
        StaticOptions.DEFAULT_STATICS.clear();
        StaticOptions.DEFAULT_STATICS.addAll(snapshot);
    }

    @Test
    public void testAddStaticReturnsSameInstance() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        assertSame(options, options.addStatic("/assets"));
    }

    @Test
    public void testAddStaticAddsPath() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic("/assets").addStatic("/public");
        assertEquals(2, options.getPaths().size());
        assertTrue(options.getPaths().contains("/assets"));
        assertTrue(options.getPaths().contains("/public"));
    }

    @Test
    public void testAddStaticDuplicate() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic("/a").addStatic("/a");
        assertEquals(1, options.getPaths().size());
    }

    @Test
    public void testAddStaticToDefaultPaths() {
        StaticOptions options = new StaticOptions();
        options.addStatic("/custom");
        assertTrue(options.getPaths().contains("/custom"));
        assertTrue(options.getPaths().contains("/favicon.ico"));
        assertTrue(options.getPaths().contains("/static"));
    }

    @Test
    public void testAddStaticNull() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic(null);
        assertTrue(options.getPaths().contains(null));
    }

    @Test(expected = NullPointerException.class)
    public void testAddStaticNullPaths() {
        StaticOptions options = new StaticOptions();
        options.setPaths(null);
        options.addStatic("/x");
    }
}
