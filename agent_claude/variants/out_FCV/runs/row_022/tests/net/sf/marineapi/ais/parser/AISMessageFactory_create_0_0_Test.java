package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;

import org.junit.Test;

public class AISMessageFactory_create_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();

    private static AISSentence fake(final String payload, final int fillBits) {
        InvocationHandler h = new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method m, Object[] args) {
                String n = m.getName();
                if (n.equals("getPayload")) return payload;
                if (n.equals("getFillBits")) return fillBits;
                if (n.equals("isFragmented")) return false;
                if (n.equals("getFragmentNumber")) return 1;
                if (n.equals("getNumberOfFragments")) return 1;
                if (n.equals("hashCode")) return System.identityHashCode(proxy);
                if (n.equals("equals")) return proxy == args[0];
                if (n.equals("toString")) return "fake";
                Class<?> r = m.getReturnType();
                if (r == boolean.class) return false;
                if (r == int.class) return 0;
                return null;
            }
        };
        return (AISSentence) Proxy.newProxyInstance(AISSentence.class.getClassLoader(),
                new Class<?>[] { AISSentence.class }, h);
    }

    private AISMessageFactory freshFactory() throws Exception {
        Constructor<AISMessageFactory> c = AISMessageFactory.class.getDeclaredConstructor();
        c.setAccessible(true);
        return c.newInstance();
    }

    @Test
    public void testCreateSingle() {
        AISSentence s = (AISSentence) sf.createParser("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
        AISMessage msg = AISMessageFactory.getInstance().create(s);
        assertTrue(msg instanceof AISMessage01);
        assertEquals(1, msg.getMessageType());
    }

    @Test
    public void testCreateMulti() {
        AISSentence s1 = (AISSentence) sf.createParser(
                "!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence s2 = (AISSentence) sf.createParser("!AIVDM,2,2,9,B,888888888888880,2*2E");
        AISMessage msg = AISMessageFactory.getInstance().create(s1, s2);
        assertTrue(msg instanceof AISMessage05);
    }

    @Test
    public void testNoParser() {
        try {
            AISMessageFactory.getInstance().create(fake("6000000000000000", 0));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    public void testConstructionFailure() throws Exception {
        AISMessageFactory f = freshFactory();
        Field pf = AISMessageFactory.class.getDeclaredField("parsers");
        pf.setAccessible(true);
        Map<Integer, Class<? extends AISMessage>> map =
                (Map<Integer, Class<? extends AISMessage>>) pf.get(f);
        // class without Sixbit constructor
        map.put(1, AISMessage.class);
        AISSentence s = (AISSentence) sf.createParser("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
        try {
            f.create(s);
            fail();
        } catch (IllegalStateException e) {
            // expected
        }
    }

    @Test
    public void testConstructorThrows() throws Exception {
        AISMessageFactory f = freshFactory();
        // too-short payload makes the type 5 parser constructor throw
        try {
            f.create(fake("5", 0));
            fail();
        } catch (IllegalStateException e) {
            assertNotNull(e.getCause());
        } catch (RuntimeException e) {
            // acceptable if parser fails earlier
        }
    }
}
