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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;

public final class GsonFactory_registerTypeAdapter_0_0_Test {
    
    private Gson originalGson;
    
    private final Map<Field, Object> builderSnapshot = new LinkedHashMap<>();
    
    private Field gsonField;
    
    private GsonBuilder builder;
    
    @Before
    public void setUp() throws Exception {
        gsonField = GsonFactory.class.getDeclaredField("gson");
        gsonField.setAccessible(true);
        originalGson = (Gson) gsonField.get(null);
        Field builderField = GsonFactory.class.getDeclaredField("GSON_BUILDER");
        builderField.setAccessible(true);
        builder = (GsonBuilder) builderField.get(null);
        for (Field each : GsonBuilder.class.getDeclaredFields()) {
            if (Modifier.isStatic(each.getModifiers())) {
                continue;
            }
            each.setAccessible(true);
            Object value = each.get(builder);
            if (value instanceof Collection) {
                builderSnapshot.put(each, new ArrayList<Object>((Collection<?>) value));
            } else if (value instanceof Map) {
                builderSnapshot.put(each, new HashMap<Object, Object>((Map<?, ?>) value));
            } else {
                builderSnapshot.put(each, value);
            }
        }
    }
    
    @SuppressWarnings({"unchecked", "rawtypes"})
    @After
    public void tearDown() throws Exception {
        for (Map.Entry<Field, Object> entry : builderSnapshot.entrySet()) {
            Field field = entry.getKey();
            Object current = field.get(builder);
            Object saved = entry.getValue();
            if (current instanceof Collection && saved instanceof Collection) {
                ((Collection) current).clear();
                ((Collection) current).addAll((Collection) saved);
            } else if (current instanceof Map && saved instanceof Map) {
                ((Map) current).clear();
                ((Map) current).putAll((Map) saved);
            } else if (!Modifier.isFinal(field.getModifiers())) {
                field.set(builder, saved);
            }
        }
        gsonField.set(null, originalGson);
    }
    
    static class Foo {
        
        private String name = "foo";
    }
    
    static class Bar {
        
        private int value = 1;
    }
    
    private static TypeAdapter<Object> constantAdapter(final String text) {
        return new TypeAdapter<Object>() {
            
            @Override
            public void write(final JsonWriter out, final Object value) throws IOException {
                out.value(text);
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
        assertEquals("{\"name\":\"foo\"}", before.toJson(new Foo()));
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("custom"));
        Gson after = GsonFactory.getGson();
        assertNotNull(after);
        assertNotSame(before, after);
        assertEquals("\"custom\"", after.toJson(new Foo()));
        assertEquals("{\"name\":\"foo\"}", before.toJson(new Foo()));
        assertNull(after.fromJson("\"x\"", Foo.class));
    }
    
    @Test
    public void assertRegisterMultipleTypeAdapters() {
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("foo-adapter"));
        GsonFactory.registerTypeAdapter(Bar.class, constantAdapter("bar-adapter"));
        Gson gson = GsonFactory.getGson();
        assertEquals("\"foo-adapter\"", gson.toJson(new Foo()));
        assertEquals("\"bar-adapter\"", gson.toJson(new Bar()));
    }
    
    @Test
    public void assertStateRestoredBetweenTests() {
        assertEquals("{\"value\":1}", GsonFactory.getGson().toJson(new Bar()));
    }
}
