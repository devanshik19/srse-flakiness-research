package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

import java.lang.reflect.Field;
import java.util.Map;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.ais.util.Sixbit;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;
import net.sf.marineapi.nmea.sentence.Checksum;

import org.junit.Test;

public class AISMessageFactory_create_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();
    private final AISMessageFactory amf = AISMessageFactory.getInstance();

    public static class ThrowingParser extends AISMessageParser {
        public ThrowingParser(Sixbit sb) {
            super(sb);
            throw new UnsupportedOperationException("boom");
        }
    }

    private AISSentence sentence(String s) {
        return (AISSentence) sf.createParser(Checksum.add(s));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Map getParsers() throws Exception {
        Field f = AISMessageFactory.class.getDeclaredField("parsers");
        f.setAccessible(true);
        return (Map) f.get(amf);
    }

    @Test
    public void testSingle() {
        AISMessage msg = amf.create(sentence("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0"));
        assertTrue(msg instanceof AISMessage01);
        assertEquals(1, msg.getMessageType());
    }

    @Test
    public void testTwoFragments() {
        AISMessage msg = amf.create(
                sentence("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0"),
                sentence("!AIVDM,2,2,9,B,888888888888880,2"));
        assertTrue(msg instanceof AISMessage05);
        assertEquals(5, msg.getMessageType());
    }

    @Test
    public void testIncorrectOrder() {
        try {
            amf.create(sentence("!AIVDM,2,2,9,B,888888888888880,2"),
                    sentence("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0"));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("Incorrect order of AIS sentences", e.getMessage());
        }
    }

    @Test
    public void testNoParser() {
        try {
            amf.create(sentence("!AIVDM,1,1,,A,6000000000,0"));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testNoSixbitConstructor() throws Exception {
        Map parsers = getParsers();
        parsers.put(6, AISMessageParser.class);
        try {
            amf.create(sentence("!AIVDM,1,1,,A,6000000000,0"));
            fail();
        } catch (IllegalStateException e) {
            assertNull(e.getCause());
        } finally {
            parsers.remove(6);
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testConstructorThrows() throws Exception {
        Map parsers = getParsers();
        parsers.put(6, ThrowingParser.class);
        try {
            amf.create(sentence("!AIVDM,1,1,,A,6000000000,0"));
            fail();
        } catch (IllegalStateException e) {
            assertTrue(e.getCause() instanceof UnsupportedOperationException);
            assertEquals("boom", e.getCause().getMessage());
        } finally {
            parsers.remove(6);
        }
    }
}
