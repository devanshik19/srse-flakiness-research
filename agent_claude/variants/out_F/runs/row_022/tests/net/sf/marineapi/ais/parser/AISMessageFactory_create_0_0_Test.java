package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

import java.lang.reflect.Field;
import java.util.Map;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;
import net.sf.marineapi.nmea.sentence.Checksum;

import org.junit.Test;

public class AISMessageFactory_create_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();
    private final AISMessageFactory amf = AISMessageFactory.getInstance();

    private AISSentence sentence(String s) {
        return (AISSentence) sf.createParser(s);
    }

    @Test
    public void testSingleton() {
        assertSame(amf, AISMessageFactory.getInstance());
    }

    @Test
    public void testCreateSingle() {
        AISMessage msg = amf.create(sentence("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26"));
        assertTrue(msg instanceof AISMessage01);
        assertEquals(1, msg.getMessageType());
    }

    @Test
    public void testCreateTwo() {
        AISSentence a = sentence("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence b = sentence("!AIVDM,2,2,9,B,888888888888880,2*2E");
        AISMessage msg = amf.create(a, b);
        assertTrue(msg instanceof AISMessage05);
        assertEquals(5, msg.getMessageType());
    }

    @Test
    public void testIncorrectOrder() {
        AISSentence a = sentence("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence b = sentence("!AIVDM,2,2,9,B,888888888888880,2*2E");
        try {
            amf.create(b, a);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("Incorrect order of AIS sentences", e.getMessage());
        }
    }

    @Test
    public void testNoParser() {
        AISSentence s = sentence(Checksum.add("!AIVDM,1,1,,A,63aEOK?P00PD2wVMdLDRhgvL289?,0"));
        try {
            amf.create(s);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @Test
    public void testConstructorThrows() {
        AISSentence s = sentence(Checksum.add("!AIVDM,1,1,,A,13aE,0"));
        try {
            amf.create(s);
            fail();
        } catch (IllegalStateException e) {
            // expected
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    public void testNoSixbitConstructor() throws Exception {
        Field f = AISMessageFactory.class.getDeclaredField("parsers");
        f.setAccessible(true);
        Map map = (Map) f.get(amf);
        Object old = map.get(1);
        map.put(1, AISMessageParser.class);
        try {
            amf.create(sentence("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26"));
            fail();
        } catch (IllegalStateException e) {
            assertNull(e.getCause());
        } finally {
            map.put(1, old);
        }
    }
}
