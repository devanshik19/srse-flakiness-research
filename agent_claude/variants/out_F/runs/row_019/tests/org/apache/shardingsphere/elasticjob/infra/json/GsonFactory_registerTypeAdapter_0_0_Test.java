package org.apache.shardingsphere.elasticjob.infra.json;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

public final class GsonFactory_registerTypeAdapter_0_0_Test {
    
    static final class FooType {
        String name = "n";
    }
    
    static final class BarType {
        int value;
    }
    
    @Test
    public void assertRegisterTypeAdapterReplacesGson() {
        Gson before = GsonFactory.getGson();
        assertEquals("{\"name\":\"n\"}", before.toJson(new FooType()));
        GsonFactory.registerTypeAdapter(FooType.class, new TypeAdapter<FooType>() {
            
            @Override
            public void write(final JsonWriter out, final FooType value) throws IOException {
                out.value("foo");
            }
            
            @Override
            public FooType read(final JsonReader in) throws IOException {
                in.nextString();
                FooType result = new FooType();
                result.name = "read";
                return result;
            }
        });
        Gson after = GsonFactory.getGson();
        assertNotSame(before, after);
        assertSame(after, GsonFactory.getGson());
        assertEquals("{\"name\":\"n\"}", before.toJson(new FooType()));
        assertEquals("\"foo\"", after.toJson(new FooType()));
        assertEquals("read", after.fromJson("\"x\"", FooType.class).name);
    }
    
    @Test
    public void assertRegisterMultipleAdaptersKeepsPrevious() {
        GsonFactory.registerTypeAdapter(BarType.class, new TypeAdapter<BarType>() {
            
            @Override
            public void write(final JsonWriter out, final BarType value) throws IOException {
                out.value(42);
            }
            
            @Override
            public BarType read(final JsonReader in) throws IOException {
                BarType result = new BarType();
                result.value = in.nextInt();
                return result;
            }
        });
        Gson gson = GsonFactory.getGson();
        assertEquals("42", gson.toJson(new BarType()));
        assertEquals(7, gson.fromJson("7", BarType.class).value);
    }
}
