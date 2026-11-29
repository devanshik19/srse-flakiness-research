package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;

import org.junit.Before;
import org.junit.Test;

public class AISMessageFactory_create_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();
    private AISMessageFactory amf;

    @Before
    public void setUp() throws Exception {
        Constructor<AISMessageFactory> c = AISMessageFactory.class.getDeclaredConstructor();
        c.setAccessible(true);
        amf = c.newInstance();
    }

    private static AISSentence stub(final String payload, final int fillBits) {
        InvocationHandler h = new InvocationHandler() {
            public Object invoke(Object proxy, Method m, Object[] args) {
                String n = m.getName();
                if (n.equals("getPayload")) return payload;
                if (n.equals("getFillBits")) return fillBits;
                if (n.equals("isFragmented")) return false;
                if (n.equals("isFirstFragment") || n.equals("isLastFragment")) return true;
                if (n.equals("getFragmentNumber") || n.equals("getNumberOfFragments")) return 1;
                if (n.equals("hashCode")) return System.identityHashCode(proxy);
                if (n.equals("equals")) return proxy == args[0];
                if (n.equals("toString")) return "stub";
                Class<?> r = m.getReturnType();
                if (r == boolean.class) return false;
                if (r == int.class) return 0;
                if (r == char.class) return 'A';
                return null;
            }
        };
        return (AISSentence) Proxy.newProxyInstance(AISSentence.class.getClassLoader(),
                new Class<?>[] { AISSentence.class }, h);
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
        try {
            amf.create(stub("6000000000000000", 0));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @Test
    public void testConstructorFails() {
        try {
            amf.create(stub("1000", 0));
            fail();
        } catch (IllegalStateException e) {
            assertTrue(e.getCause() instanceof IllegalArgumentException);
        }
    }

    @Test
    public void testSingletonCreate() {
        AISSentence s = (AISSentence) sf.createParser("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
        AISMessage msg = AISMessageFactory.getInstance().create(s);
        assertEquals(1, msg.getMessageType());
    }
}
