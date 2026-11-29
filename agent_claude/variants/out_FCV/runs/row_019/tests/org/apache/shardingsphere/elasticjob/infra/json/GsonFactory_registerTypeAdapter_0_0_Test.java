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
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;

public final class GsonFactory_registerTypeAdapter_0_0_Test {
    
    private Object originalGson;
    
    private GsonBuilder builder;
    
    private final Map<Field, Object> savedBuilderState = new HashMap<>();
    
    static class Foo {
        private String name = "x";
    }
    
    static class Bar {
        private int v = 1;
    }
    
    @Before
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void setUp() throws Exception {
        Field gsonField = GsonFactory.class.getDeclaredField("gson");
        gsonField.setAccessible(true);
        originalGson = gsonField.get(null);
        Field builderField = GsonFactory.class.getDeclaredField("GSON_BUILDER");
        builderField.setAccessible(true);
        builder = (GsonBuilder) builderField.get(null);
        for (Field f : GsonBuilder.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            f.setAccessible(true);
            Object v = f.get(builder);
            if (v instanceof Collection) {
                savedBuilderState.put(f, new ArrayList((Collection) v));
            } else if (v instanceof Map) {
                savedBuilderState.put(f, new LinkedHashMap((Map) v));
            } else {
                savedBuilderState.put(f, v);
            }
        }
    }
    
    @After
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void tearDown() throws Exception {
        for (Map.Entry<Field, Object> e : savedBuilderState.entrySet()) {
            Field f = e.getKey();
            Object current = f.get(builder);
            if (current instanceof Collection && e.getValue() instanceof Collection) {
                ((Collection) current).clear();
                ((Collection) current).addAll((Collection) e.getValue());
            } else if (current instanceof Map && e.getValue() instanceof Map) {
                ((Map) current).clear();
                ((Map) current).putAll((Map) e.getValue());
            } else if (!Modifier.isFinal(f.getModifiers())) {
                f.set(builder, e.getValue());
            }
        }
        Field gsonField = GsonFactory.class.getDeclaredField("gson");
        gsonField.setAccessible(true);
        gsonField.set(null, originalGson);
    }
    
    private TypeAdapter<Object> adapter(final String output) {
        return new TypeAdapter<Object>() {
            
            @Override
            public void write(final JsonWriter out, final Object value) throws IOException {
                out.value(output);
            }
            
            @Override
            public Object read(final JsonReader in) throws IOException {
                in.skipValue();
                return null;
            }
        };
    }
    
    @Test
    public void assertRegisterTypeAdapterRecreatesGson() {
        Gson before = GsonFactory.getGson();
        GsonFactory.registerTypeAdapter(Foo.class, adapter("foo"));
        Gson after = GsonFactory.getGson();
        assertNotNull(after);
        assertNotSame(before, after);
        assertEquals("{\"name\":\"x\"}", before.toJson(new Foo()));
        assertEquals("\"foo\"", after.toJson(new Foo()));
    }
    
    @Test
    public void assertRegisterMultipleTypeAdapters() {
        GsonFactory.registerTypeAdapter(Foo.class, adapter("foo"));
        GsonFactory.registerTypeAdapter(Bar.class, adapter("bar"));
        Gson gson = GsonFactory.getGson();
        assertEquals("\"foo\"", gson.toJson(new Foo()));
        assertEquals("\"bar\"", gson.toJson(new Bar()));
        assertEquals(null, gson.fromJson("\"anything\"", Foo.class));
    }
}
