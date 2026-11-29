package org.apache.shardingsphere.elasticjob.infra.json;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNotNull;

public class GsonFactory_registerTypeAdapter_0_0_Test {
    
    static final class Foo {
        
        private String value;
        
        Foo(final String value) {
            this.value = value;
        }
    }
    
    static final class FooAdapter extends TypeAdapter<Foo> {
        
        @Override
        public void write(final JsonWriter out, final Foo foo) throws IOException {
            out.value("custom:" + foo.value);
        }
        
        @Override
        public Foo read(final JsonReader in) throws IOException {
            return new Foo("read:" + in.nextString());
        }
    }
    
    @Test
    public void assertRegisterTypeAdapter() {
        Gson before = GsonFactory.getGson();
        GsonFactory.registerTypeAdapter(Foo.class, new FooAdapter());
        Gson after = GsonFactory.getGson();
        assertNotNull(after);
        assertNotSame(before, after);
        assertEquals("\"custom:abc\"", after.toJson(new Foo("abc")));
        assertEquals("read:xyz", after.fromJson("\"xyz\"", Foo.class).value);
    }
    
    @Test
    public void assertRegisterTypeAdapterAffectsOnlyRegisteredType() {
        GsonFactory.registerTypeAdapter(Foo.class, new FooAdapter());
        assertEquals("\"s\"", GsonFactory.getGson().toJson("s"));
        assertNotNull(GsonFactory.getJsonParser());
    }
}
