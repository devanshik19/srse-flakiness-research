package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;

import org.junit.Test;

public class AISMessageFactory_create_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();
    private final AISMessageFactory amf = AISMessageFactory.getInstance();

    private static AISSentence proxy(final String payload, final int fillBits) {
        return (AISSentence) Proxy.newProxyInstance(AISSentence.class.getClassLoader(),
                new Class<?>[] { AISSentence.class }, new InvocationHandler() {
                    @Override
                    public Object invoke(Object p, Method m, Object[] args) {
                        String n = m.getName();
                        if (n.equals("isFragmented")) return false;
                        if (n.equals("getFragmentNumber")) return 1;
                        if (n.equals("getNumberOfFragments")) return 1;
                        if (n.equals("getPayload")) return payload;
                        if (n.equals("getFillBits")) return fillBits;
                        if (n.equals("hashCode")) return System.identityHashCode(p);
                        if (n.equals("equals")) return p == args[0];
                        if (n.equals("toString")) return "proxy";
                        return null;
                    }
                });
    }

    @Test
    public void testCreateSingle() {
        AISSentence s = (AISSentence) sf.createParser("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
        AISMessage msg = amf.create(s);
        assertTrue(msg instanceof AISMessage01);
        assertEquals(1, msg.getMessageType());
    }

    @Test
    public void testCreateTwo() {
        AISSentence s1 = (AISSentence) sf.createParser("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence s2 = (AISSentence) sf.createParser("!AIVDM,2,2,9,B,888888888888880,2*2E");
        AISMessage msg = amf.create(s1, s2);
        assertTrue(msg instanceof AISMessage05);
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
    public void testUnsupportedType() {
        // '6' -> type 6, not supported
        try {
            amf.create(proxy("6000000000000000000000000000", 0));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @Test(expected = IllegalStateException.class)
    public void testConstructorFails() {
        // type 1 with too short payload
        amf.create(proxy("1", 0));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEmptyPayload() {
        amf.create(proxy("", 0));
    }
}
