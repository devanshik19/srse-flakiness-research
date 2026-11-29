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
    public void testAddStaticReturnsSameInstance() {
        StaticOptions options = new StaticOptions();
        assertSame(options, options.addStatic("/assets"));
        assertTrue(options.getPaths().contains("/assets"));
    }

    @Test
    public void testAddStaticKeepsDefaults() {
        StaticOptions options = StaticOptions.create();
        options.addStatic("/public");
        Set<String> paths = options.getPaths();
        assertTrue(paths.contains("/favicon.ico"));
        assertTrue(paths.contains("/robots.txt"));
        assertTrue(paths.contains("/static"));
        assertTrue(paths.contains("/webjars/"));
        assertTrue(paths.contains("/public"));
        assertEquals(backup.size() + (backup.contains("/public") ? 0 : 1), paths.size());
    }

    @Test
    public void testAddStaticDuplicate() {
        StaticOptions options = new StaticOptions();
        options.addStatic("/dup").addStatic("/dup");
        int count = 0;
        for (String p : options.getPaths()) {
            if ("/dup".equals(p)) count++;
        }
        assertEquals(1, count);
    }

    @Test
    public void testAddStaticNull() {
        StaticOptions options = new StaticOptions();
        options.addStatic(null);
        assertTrue(options.getPaths().contains(null));
    }

    @Test
    public void testAddStaticCustomPaths() {
        StaticOptions options = new StaticOptions();
        Set<String> custom = new HashSet<>();
        options.setPaths(custom);
        options.addStatic("/x").addStatic("/y");
        assertEquals(2, custom.size());
        assertTrue(custom.contains("/x"));
        assertTrue(custom.contains("/y"));
        assertFalse(StaticOptions.DEFAULT_STATICS.contains("/x"));
    }

    @Test(expected = NullPointerException.class)
    public void testAddStaticNullPaths() {
        StaticOptions options = new StaticOptions();
        options.setPaths(null);
        options.addStatic("/a");
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testAddStaticUnmodifiablePaths() {
        StaticOptions options = new StaticOptions();
        options.setPaths(java.util.Collections.<String>emptySet());
        options.addStatic("/a");
    }
}
