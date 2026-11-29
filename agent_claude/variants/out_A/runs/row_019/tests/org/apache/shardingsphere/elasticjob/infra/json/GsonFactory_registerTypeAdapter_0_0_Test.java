package org.apache.shardingsphere.elasticjob.infra.json;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import org.junit.Test;

import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;

public class GsonFactory_registerTypeAdapter_0_0_Test {
    
    static final class Marker {
        private String value;
        
        Marker(final String value) {
            this.value = value;
        }
    }
    
    static final class MarkerAdapter extends TypeAdapter<Marker> {
        @Override
        public void write(final JsonWriter out, final Marker value) throws IOException {
            out.value("custom-" + value.value);
        }
        
        @Override
        public Marker read(final JsonReader in) throws IOException {
            return new Marker("read-" + in.nextString());
        }
    }
    
    @Test
    public void assertRegisterTypeAdapter() {
        Gson before = GsonFactory.getGson();
        GsonFactory.registerTypeAdapter(Marker.class, new MarkerAdapter());
        Gson after = GsonFactory.getGson();
        assertNotNull(after);
        assertNotSame(before, after);
        assertEquals("\"custom-x\"", after.toJson(new Marker("x")));
        assertEquals("read-y", after.fromJson("\"y\"", Marker.class).value);
    }
    
    @Test
    public void assertGetJsonParser() {
        assertNotNull(GsonFactory.getJsonParser());
    }
}
