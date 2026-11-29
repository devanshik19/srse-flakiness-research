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
    public void testAddStaticWithOwnSet() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        StaticOptions result = options.addStatic("/assets");
        assertSame(options, result);
        assertTrue(options.getPaths().contains("/assets"));
        assertEquals(1, options.getPaths().size());
        assertFalse(StaticOptions.DEFAULT_STATICS.contains("/assets"));
    }

    @Test
    public void testAddStaticDefaultPaths() {
        StaticOptions options = StaticOptions.create();
        int before = options.getPaths().size();
        assertSame(options, options.addStatic("/public"));
        assertTrue(options.getPaths().contains("/public"));
        assertEquals(before + 1, options.getPaths().size());
        assertTrue(options.getPaths().contains("/static"));
    }

    @Test
    public void testAddDuplicateAndChain() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic("/a").addStatic("/a").addStatic("/b");
        assertEquals(2, options.getPaths().size());
    }

    @Test
    public void testAddNull() {
        StaticOptions options = new StaticOptions();
        options.setPaths(new HashSet<>());
        options.addStatic(null);
        assertTrue(options.getPaths().contains(null));
    }

    @Test(expected = NullPointerException.class)
    public void testNullPaths() {
        StaticOptions options = new StaticOptions();
        options.setPaths(null);
        options.addStatic("/x");
    }
}
