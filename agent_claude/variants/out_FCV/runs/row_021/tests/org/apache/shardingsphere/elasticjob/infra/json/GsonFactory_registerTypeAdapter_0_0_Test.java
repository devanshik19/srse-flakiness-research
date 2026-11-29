package org.apache.shardingsphere.elasticjob.infra.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public final class GsonFactory_registerTypeAdapter_0_0_Test {
    
    private Gson originalGson;
    
    private List<Object> originalFactories;
    
    private Field gsonField;
    
    private List<Object> factories;
    
    static final class Foo {
        
        private String name = "foo";
    }
    
    static final class Bar {
        
        private int value = 1;
    }
    
    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        gsonField = GsonFactory.class.getDeclaredField("gson");
        gsonField.setAccessible(true);
        originalGson = (Gson) gsonField.get(null);
        Field builderField = GsonFactory.class.getDeclaredField("GSON_BUILDER");
        builderField.setAccessible(true);
        GsonBuilder builder = (GsonBuilder) builderField.get(null);
        Field factoriesField = GsonBuilder.class.getDeclaredField("factories");
        factoriesField.setAccessible(true);
        factories = (List<Object>) factoriesField.get(builder);
        originalFactories = new ArrayList<>(factories);
    }
    
    @After
    public void tearDown() throws Exception {
        synchronized (GsonFactory.class) {
            factories.clear();
            factories.addAll(originalFactories);
            gsonField.set(null, originalGson);
        }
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
        assertEquals("{\"name\":\"foo\"}", before.toJson(new Foo()));
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("custom"));
        Gson after = GsonFactory.getGson();
        assertNotSame(before, after);
        assertEquals("\"custom\"", after.toJson(new Foo()));
        assertEquals("{\"name\":\"foo\"}", before.toJson(new Foo()));
        assertNull(after.fromJson("\"x\"", Foo.class));
        assertSame(after, GsonFactory.getGson());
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
    public void assertLaterRegistrationOverrides() {
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("first"));
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("second"));
        assertEquals("\"second\"", GsonFactory.getGson().toJson(new Foo()));
    }
    
    @Test
    public void assertUnregisteredTypeUnaffected() {
        GsonFactory.registerTypeAdapter(Foo.class, constantAdapter("custom"));
        assertEquals("{\"value\":1}", GsonFactory.getGson().toJson(new Bar()));
    }
}
