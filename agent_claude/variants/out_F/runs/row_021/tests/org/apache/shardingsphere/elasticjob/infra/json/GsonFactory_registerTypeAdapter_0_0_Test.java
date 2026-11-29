package org.apache.shardingsphere.elasticjob.infra.json;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public final class GsonFactory_registerTypeAdapter_0_0_Test {
    
    static final class FooType {
        private String value = "x";
    }
    
    static final class BarType {
        private int num = 1;
    }
    
    @Test
    public void assertRegisterTypeAdapterChangesGsonInstance() {
        Gson before = GsonFactory.getGson();
        assertEquals("{\"value\":\"x\"}", before.toJson(new FooType()));
        GsonFactory.registerTypeAdapter(FooType.class, new TypeAdapter<FooType>() {
            
            @Override
            public void write(final JsonWriter out, final FooType value) throws IOException {
                out.value("foo-" + value.value);
            }
            
            @Override
            public FooType read(final JsonReader in) throws IOException {
                FooType result = new FooType();
                result.value = in.nextString();
                return result;
            }
        });
        Gson after = GsonFactory.getGson();
        assertNotSame(before, after);
        assertEquals("{\"value\":\"x\"}", before.toJson(new FooType()));
        assertEquals("\"foo-x\"", after.toJson(new FooType()));
        assertEquals("abc", after.fromJson("\"abc\"", FooType.class).value);
    }
    
    @Test
    public void assertRegisterMultipleAdaptersKeepsPrevious() {
        GsonFactory.registerTypeAdapter(BarType.class, new TypeAdapter<BarType>() {
            
            @Override
            public void write(final JsonWriter out, final BarType value) throws IOException {
                out.value(value.num * 10);
            }
            
            @Override
            public BarType read(final JsonReader in) throws IOException {
                BarType result = new BarType();
                result.num = in.nextInt();
                return result;
            }
        });
        Gson gson = GsonFactory.getGson();
        assertNotNull(gson);
        assertEquals("10", gson.toJson(new BarType()));
        assertEquals(7, gson.fromJson("7", BarType.class).num);
    }
    
    @Test
    public void assertPrivateConstructor() throws Exception {
        Constructor<GsonFactory> constructor = GsonFactory.class.getDeclaredConstructor();
        assertTrue(Modifier.isPrivate(constructor.getModifiers()));
        constructor.setAccessible(true);
        assertNotNull(constructor.newInstance());
    }
}
