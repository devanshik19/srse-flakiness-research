package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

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
    private final AISMessageFactory amf = AISMessageFactory.getInstance();

    private static AISSentence fake(final String payload, final int fillBits) {
        return (AISSentence) Proxy.newProxyInstance(AISSentence.class.getClassLoader(),
                new Class<?>[] { AISSentence.class }, new InvocationHandler() {
                    public Object invoke(Object p, Method m, Object[] a) {
                        String n = m.getName();
                        if (n.equals("isFragmented")) return false;
                        if (n.equals("getFragmentNumber")) return 1;
                        if (n.equals("getNumberOfFragments")) return 1;
                        if (n.equals("getPayload")) return payload;
                        if (n.equals("getFillBits")) return fillBits;
                        if (n.equals("hashCode")) return System.identityHashCode(p);
                        if (n.equals("equals")) return p == a[0];
                        if (n.equals("toString")) return "fake";
                        return null;
                    }
                });
    }

    @Test
    public void testSingle() {
        AISSentence s = (AISSentence) sf.createParser("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
        AISMessage msg = amf.create(s);
        assertTrue(msg instanceof AISMessage01);
        assertEquals(1, msg.getMessageType());
    }

    @Test
    public void testTwo() {
        AISSentence a = (AISSentence) sf.createParser("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence b = (AISSentence) sf.createParser("!AIVDM,2,2,9,B,888888888888880,2*2E");
        AISMessage msg = amf.create(a, b);
        assertTrue(msg instanceof AISMessage05);
    }

    @Test
    public void testNoParser() {
        try {
            amf.create(fake("6000000000000000000000000000", 0));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @Test(expected = IllegalStateException.class)
    public void testConstructorFails() {
        amf.create(fake("10000", 0));
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testNoSixbitConstructor() throws Exception {
        Field f = AISMessageFactory.class.getDeclaredField("parsers");
        f.setAccessible(true);
        Map<Integer, Class<? extends AISMessage>> map =
                (Map<Integer, Class<? extends AISMessage>>) f.get(amf);
        map.put(7, AISMessage.class);
        try {
            amf.create(fake("7000000000000000000000000000", 0));
            fail();
        } catch (IllegalStateException e) {
            // expected
        } finally {
            map.remove(7);
        }
    }
}
