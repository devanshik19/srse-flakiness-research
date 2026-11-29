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
import static org.junit.Assert.assertNull;

public final class GsonFactory_registerTypeAdapter_0_0_Test {
    
    private Gson originalGson;
    
    private GsonBuilder builder;
    
    private final Map<Field, Object> savedBuilderState = new HashMap<>();
    
    static class Foo {
        String name = "n";
    }
    
    static class Bar {
        int v = 1;
    }
    
    @Before
    public void setUp() throws Exception {
        Field gsonField = GsonFactory.class.getDeclaredField("gson");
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
                savedBuilderState.put(each, new ArrayList<Object>((Collection<?>) value));
            } else if (value instanceof Map) {
                savedBuilderState.put(each, new LinkedHashMap<Object, Object>((Map<?, ?>) value));
            } else {
                savedBuilderState.put(each, value);
            }
        }
    }
    
    @SuppressWarnings({"unchecked", "rawtypes"})
    @After
    public void tearDown() throws Exception {
        for (Map.Entry<Field, Object> entry : savedBuilderState.entrySet()) {
            Field field = entry.getKey();
            Object current = field.get(builder);
            Object saved = entry.getValue();
            if (current instanceof Collection) {
                ((Collection) current).clear();
                ((Collection) current).addAll((Collection) saved);
            } else if (current instanceof Map) {
                ((Map) current).clear();
                ((Map) current).putAll((Map) saved);
            } else if (!Modifier.isFinal(field.getModifiers())) {
                field.set(builder, saved);
            }
        }
        Field gsonField = GsonFactory.class.getDeclaredField("gson");
        gsonField.setAccessible(true);
        gsonField.set(null, originalGson);
    }
    
    private TypeAdapter<Object> constantAdapter(final String text) {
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
    public void assertRegisterTypeAdapterReplacesGson() {
        Gson before = GsonFactory.getGson();
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("foo"));
        Gson after = GsonFactory.getGson();
        assertNotSame(before, after);
        assertEquals("{\"name\":\"n\"}", before.toJson(new Foo()));
        assertEquals("\"foo\"", after.toJson(new Foo()));
        assertNull(after.fromJson("\"x\"", Foo.class));
    }
    
    @Test
    public void assertRegisterMultipleTypeAdaptersAccumulate() {
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("foo"));
        GsonFactory.registerTypeAdapter(Bar.class, constantAdapter("bar"));
        Gson gson = GsonFactory.getGson();
        assertEquals("\"foo\"", gson.toJson(new Foo()));
        assertEquals("\"bar\"", gson.toJson(new Bar()));
    }
    
    @Test
    public void assertRestoredStateIsClean() {
        assertEquals("{\"name\":\"n\"}", GsonFactory.getGson().toJson(new Foo()));
    }
    
    @Test(expected = IllegalArgumentException.class)
    public void assertRegisterTypeAdapterWithInvalidAdapter() {
        GsonFactory.registerTypeAdapter(Foo.class, null);
    }
}
