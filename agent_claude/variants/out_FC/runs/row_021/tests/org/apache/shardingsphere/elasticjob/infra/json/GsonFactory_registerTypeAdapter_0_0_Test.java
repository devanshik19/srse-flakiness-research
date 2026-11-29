package org.apache.shardingsphere.elasticjob.infra.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

public final class GsonFactory_registerTypeAdapter_0_0_Test {
    
    private Gson originalGson;
    
    private GsonBuilder builder;
    
    private final Map<Field, Object> builderSnapshot = new HashMap<>();
    
    public static class Foo {
        
        private String name = "x";
    }
    
    public static class Bar {
        
        private int v = 1;
    }
    
    private static Field gsonField() throws Exception {
        Field f = GsonFactory.class.getDeclaredField("gson");
        f.setAccessible(true);
        return f;
    }
    
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Before
    public void setUp() throws Exception {
        originalGson = (Gson) gsonField().get(null);
        Field bf = GsonFactory.class.getDeclaredField("GSON_BUILDER");
        bf.setAccessible(true);
        builder = (GsonBuilder) bf.get(null);
        for (Field f : GsonBuilder.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            f.setAccessible(true);
            Object value = f.get(builder);
            if (value instanceof List) {
                builderSnapshot.put(f, new ArrayList((List) value));
            } else if (value instanceof Map) {
                builderSnapshot.put(f, new LinkedHashMap((Map) value));
            }
        }
    }
    
    @SuppressWarnings({"unchecked", "rawtypes"})
    @After
    public void tearDown() throws Exception {
        for (Map.Entry<Field, Object> entry : builderSnapshot.entrySet()) {
            Object current = entry.getKey().get(builder);
            if (current instanceof Collection) {
                ((Collection) current).clear();
                ((Collection) current).addAll((Collection) entry.getValue());
            } else if (current instanceof Map) {
                ((Map) current).clear();
                ((Map) current).putAll((Map) entry.getValue());
            }
        }
        gsonField().set(null, originalGson);
    }
    
    private static TypeAdapter<Object> constantAdapter(final String value) {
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
    public void assertRegisterTypeAdapterReplacesGson() {
        Gson before = GsonFactory.getGson();
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("foo"));
        Gson after = GsonFactory.getGson();
        assertNotSame(before, after);
        assertSame(after, GsonFactory.getGson());
        assertEquals("{\"name\":\"x\"}", before.toJson(new Foo()));
        assertEquals("\"foo\"", after.toJson(new Foo()));
    }
    
    @Test
    public void assertRegisterMultipleTypeAdapters() {
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("foo"));
        GsonFactory.registerTypeAdapter(Bar.class, constantAdapter("bar"));
        Gson gson = GsonFactory.getGson();
        assertEquals("\"foo\"", gson.toJson(new Foo()));
        assertEquals("\"bar\"", gson.toJson(new Bar()));
    }
    
    @Test
    public void assertStateRestored() {
        assertEquals("{\"v\":1}", GsonFactory.getGson().toJson(new Bar()));
    }
}
