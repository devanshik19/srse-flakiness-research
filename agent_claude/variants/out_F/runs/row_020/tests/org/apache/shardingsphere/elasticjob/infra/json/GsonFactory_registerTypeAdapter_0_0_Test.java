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
    
    static final class FooA {
        private String name = "a";
    }
    
    static final class FooB {
        private String name = "b";
    }
    
    private static TypeAdapter constantAdapter(final String value) {
        return new TypeAdapter() {
            
            @Override
            public Object read(final JsonReader in) throws IOException {
                in.skipValue();
                return null;
            }
            
            @Override
            public void write(final JsonWriter out, final Object v) throws IOException {
                out.value(value);
            }
        };
    }
    
    @Test
    public void assertRegisterCreatesNewGson() {
        Gson before = GsonFactory.getGson();
        assertEquals("{\"name\":\"a\"}", before.toJson(new FooA()));
        GsonFactory.registerTypeAdapter(FooA.class, constantAdapter("x"));
        Gson after = GsonFactory.getGson();
        assertNotSame(before, after);
        assertSame(after, GsonFactory.getGson());
        assertEquals("\"x\"", after.toJson(new FooA()));
        assertEquals("{\"name\":\"a\"}", before.toJson(new FooA()));
    }
    
    @Test
    public void assertRegisterKeepsPreviousAdapters() {
        GsonFactory.registerTypeAdapter(FooB.class, constantAdapter("y"));
        assertEquals("\"y\"", GsonFactory.getGson().toJson(new FooB()));
        GsonFactory.registerTypeAdapter(FooB.class, constantAdapter("z"));
        assertEquals("\"z\"", GsonFactory.getGson().toJson(new FooB()));
        assertEquals("\"k\"", GsonFactory.getGson().toJson("k"));
    }
    
    @Test(expected = NullPointerException.class)
    public void assertRegisterNullType() {
        GsonFactory.registerTypeAdapter(null, constantAdapter("n"));
    }
}
