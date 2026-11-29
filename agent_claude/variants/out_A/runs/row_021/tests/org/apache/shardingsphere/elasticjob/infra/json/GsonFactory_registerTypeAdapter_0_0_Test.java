package org.apache.shardingsphere.elasticjob.infra.json;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

public final class GsonFactory_registerTypeAdapter_0_0_Test {
    
    static final class FooBean {
        private String name = "x";
    }
    
    static final class BarBean {
        private int value = 1;
    }
    
    @Test
    public void assertRegisterTypeAdapterReplacesGson() {
        Gson before = GsonFactory.getGson();
        assertEquals("{\"name\":\"x\"}", before.toJson(new FooBean()));
        GsonFactory.registerTypeAdapter(FooBean.class, new TypeAdapter<FooBean>() {
            
            @Override
            public void write(final JsonWriter out, final FooBean value) throws IOException {
                out.value("foo");
            }
            
            @Override
            public FooBean read(final JsonReader in) throws IOException {
                in.nextString();
                FooBean result = new FooBean();
                result.name = "read";
                return result;
            }
        });
        Gson after = GsonFactory.getGson();
        assertNotNull(after);
        assertNotSame(before, after);
        assertSame(after, GsonFactory.getGson());
        assertEquals("{\"name\":\"x\"}", before.toJson(new FooBean()));
        assertEquals("\"foo\"", after.toJson(new FooBean()));
        assertEquals("read", after.fromJson("\"foo\"", FooBean.class).name);
    }
    
    @Test
    public void assertRegisterMultipleTypeAdaptersAccumulate() {
        GsonFactory.registerTypeAdapter(BarBean.class, new TypeAdapter<BarBean>() {
            
            @Override
            public void write(final JsonWriter out, final BarBean value) throws IOException {
                out.value(value.value * 100);
            }
            
            @Override
            public BarBean read(final JsonReader in) throws IOException {
                BarBean result = new BarBean();
                result.value = in.nextInt() / 100;
                return result;
            }
        });
        Gson gson = GsonFactory.getGson();
        assertEquals("100", gson.toJson(new BarBean()));
        assertEquals(3, gson.fromJson("300", BarBean.class).value);
    }
}
