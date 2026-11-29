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
        return (AISSentence) sf.createParser(Checksum.add(s));
    }

    @Test
    public void testSingle() {
        AISMessage msg = amf.create(sentence("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0"));
        assertTrue(msg instanceof AISMessage01);
        assertEquals(1, msg.getMessageType());
    }

    @Test
    public void testMulti() {
        AISSentence a = sentence("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0");
        AISSentence b = sentence("!AIVDM,2,2,9,B,888888888888880,2");
        AISMessage msg = amf.create(a, b);
        assertTrue(msg instanceof AISMessage05);
        assertEquals(5, msg.getMessageType());
    }

    @Test
    public void testNoParser() {
        try {
            amf.create(sentence("!AIVDM,1,1,,A,63aEOK?P00PD2wVMdLDRhgvL289?,0"));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @Test
    public void testConstructorFails() {
        try {
            amf.create(sentence("!AIVDM,1,1,,A,13aEOK,0"));
            fail();
        } catch (IllegalStateException e) {
            assertTrue(e.getCause() instanceof IllegalArgumentException);
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testNoSuchConstructor() throws Exception {
        Field f = AISMessageFactory.class.getDeclaredField("parsers");
        f.setAccessible(true);
        Map<Integer, Class<? extends AISMessage>> parsers = (Map<Integer, Class<? extends AISMessage>>) f.get(amf);
        Class<? extends AISMessage> orig = parsers.get(6);
        parsers.put(6, AISMessage.class);
        try {
            amf.create(sentence("!AIVDM,1,1,,A,63aEOK?P00PD2wVMdLDRhgvL289?,0"));
            fail();
        } catch (IllegalStateException e) {
            assertNull(e.getCause());
        } finally {
            if (orig == null) {
                parsers.remove(6);
            } else {
                parsers.put(6, orig);
            }
        }
    }
}
