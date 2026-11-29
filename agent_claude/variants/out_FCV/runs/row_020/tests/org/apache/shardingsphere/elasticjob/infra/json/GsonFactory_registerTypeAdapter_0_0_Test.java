package org.apache.shardingsphere.elasticjob.infra.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

public class GsonFactory_registerTypeAdapter_0_0_Test {
    
    private Gson originalGson;
    
    private List<Object> originalFactories;
    
    static class Foo {
        int x = 1;
    }
    
    static class Bar {
        int y = 2;
    }
    
    private static Field field(final Class<?> clazz, final String name) throws Exception {
        Field f = clazz.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }
    
    @SuppressWarnings("unchecked")
    private static List<Object> factories() throws Exception {
        GsonBuilder builder = (GsonBuilder) field(GsonFactory.class, "GSON_BUILDER").get(null);
        return (List<Object>) field(GsonBuilder.class, "factories").get(builder);
    }
    
    @Before
    public void setUp() throws Exception {
        originalGson = (Gson) field(GsonFactory.class, "gson").get(null);
        originalFactories = new ArrayList<>(factories());
    }
    
    @After
    public void tearDown() throws Exception {
        List<Object> f = factories();
        f.clear();
        f.addAll(originalFactories);
        field(GsonFactory.class, "gson").set(null, originalGson);
    }
    
    private static TypeAdapter<Object> adapter(final String value) {
        return new TypeAdapter<Object>() {
            
            @Override
            public void write(final JsonWriter out, final Object v) throws IOException {
                out.value(value);
            }
            
            @Override
            public Object read(final JsonReader in) throws IOException {
                in.skipValue();
                return null;
            }
        };
    }
    
    @Test
    public void assertRegisterTypeAdapterCreatesNewGson() {
        Gson before = GsonFactory.getGson();
        GsonFactory.registerTypeAdapter(Foo.class, adapter("foo"));
        Gson after = GsonFactory.getGson();
        assertNotSame(before, after);
        assertSame(after, GsonFactory.getGson());
        assertEquals("\"foo\"", after.toJson(new Foo()));
        assertEquals("{\"x\":1}", before.toJson(new Foo()));
    }
    
    @Test
    public void assertRegisterMultipleTypeAdapters() {
        GsonFactory.registerTypeAdapter(Foo.class, adapter("foo"));
        GsonFactory.registerTypeAdapter(Bar.class, adapter("bar"));
        Gson gson = GsonFactory.getGson();
        assertEquals("\"foo\"", gson.toJson(new Foo()));
        assertEquals("\"bar\"", gson.toJson(new Bar()));
    }
    
    @Test
    public void assertRestoredStateHasNoAdapter() throws Exception {
        GsonFactory.registerTypeAdapter(Foo.class, adapter("foo"));
        assertEquals(originalFactories.size() + 1, factories().size());
    }
}
