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

    private static AISSentence proxy(final String payload, final boolean fragmented,
            final int fragNr, final int fill) {
        return (AISSentence) Proxy.newProxyInstance(AISSentence.class.getClassLoader(),
                new Class<?>[] { AISSentence.class }, new InvocationHandler() {
                    @Override
                    public Object invoke(Object p, Method m, Object[] a) {
                        String n = m.getName();
                        if (n.equals("getPayload")) return payload;
                        if (n.equals("isFragmented")) return fragmented;
                        if (n.equals("getFragmentNumber")) return fragNr;
                        if (n.equals("getFillBits")) return fill;
                        if (n.equals("getNumberOfFragments")) return 1;
                        if (n.equals("hashCode")) return 1;
                        if (n.equals("equals")) return p == a[0];
                        if (n.equals("toString")) return "proxy";
                        Class<?> r = m.getReturnType();
                        if (r == boolean.class) return false;
                        if (r == int.class) return 0;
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
        AISSentence s1 = (AISSentence) sf.createParser("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence s2 = (AISSentence) sf.createParser("!AIVDM,2,2,9,B,888888888888880,2*2E");
        AISMessage msg = amf.create(s1, s2);
        assertTrue(msg instanceof AISMessage05);
        assertEquals(5, msg.getMessageType());
    }

    @Test
    public void testIncorrectOrder() {
        AISSentence s1 = (AISSentence) sf.createParser("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence s2 = (AISSentence) sf.createParser("!AIVDM,2,2,9,B,888888888888880,2*2E");
        try {
            amf.create(s2, s1);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("Incorrect order of AIS sentences", e.getMessage());
        }
    }

    @Test
    public void testNoParser() {
        // '6' -> message type 6, unsupported
        AISSentence s = proxy("6000000000000000000000000000", false, 1, 0);
        try {
            amf.create(s);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testConstructorFailure() throws Exception {
        Field f = AISMessageFactory.class.getDeclaredField("parsers");
        f.setAccessible(true);
        Map<Integer, Class<? extends AISMessage>> parsers =
                (Map<Integer, Class<? extends AISMessage>>) f.get(amf);
        parsers.put(6, AISMessage.class);
        try {
            amf.create(proxy("6000000000000000000000000000", false, 1, 0));
            fail();
        } catch (IllegalStateException e) {
            assertNull(e.getCause());
        } finally {
            parsers.remove(6);
        }
    }

    @Test
    public void testConstructorThrows() {
        // type 1 but far too short -> parser constructor throws
        try {
            amf.create(proxy("1", false, 1, 0));
            fail();
        } catch (IllegalStateException e) {
            assertNotNull(e.getCause());
        }
    }
}
