package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class AISMessageFactory_create_0_0_Test {

    private SentenceFactory sf;
    private AISMessageFactory amf;
    private Field parsersField;
    private Map<Integer, Class<? extends AISMessage>> originalParsers;

    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        sf = SentenceFactory.getInstance();
        amf = AISMessageFactory.getInstance();
        parsersField = AISMessageFactory.class.getDeclaredField("parsers");
        parsersField.setAccessible(true);
        originalParsers = (Map<Integer, Class<? extends AISMessage>>) parsersField.get(amf);
        // use a copy so modifications never leak
        parsersField.set(amf, new HashMap<Integer, Class<? extends AISMessage>>(originalParsers));
    }

    @After
    public void tearDown() throws Exception {
        parsersField.set(amf, originalParsers);
    }

    private static String withChecksum(String body) {
        int sum = 0;
        for (int i = 1; i < body.length(); i++) {
            sum ^= body.charAt(i);
        }
        return body + "*" + String.format("%02X", sum);
    }

    private AISSentence sentence(String s) {
        return (AISSentence) sf.createParser(s);
    }

    @Test
    public void testCreateSingle() {
        AISMessage msg = amf.create(sentence("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26"));
        assertTrue(msg instanceof AISMessage01);
        assertEquals(1, msg.getMessageType());
    }

    @Test
    public void testCreateFragmented() {
        AISMessage msg = amf.create(
                sentence("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09"),
                sentence("!AIVDM,2,2,9,B,888888888888880,2*2E"));
        assertTrue(msg instanceof AISMessage05);
        assertEquals(5, msg.getMessageType());
    }

    @Test
    public void testIncorrectOrder() {
        try {
            amf.create(sentence("!AIVDM,2,2,9,B,888888888888880,2*2E"),
                    sentence("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09"));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("Incorrect order of AIS sentences", e.getMessage());
        }
    }

    @Test
    public void testNoParser() {
        String s = withChecksum("!AIVDM,1,1,,A,63aEOK?P00PD2wVMdLDRhgvL289?,0");
        try {
            amf.create(sentence(s));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testConstructorFailure() throws Exception {
        Map<Integer, Class<? extends AISMessage>> p =
                (Map<Integer, Class<? extends AISMessage>>) parsersField.get(amf);
        p.put(6, AISMessage.class);
        String s = withChecksum("!AIVDM,1,1,,A,63aEOK?P00PD2wVMdLDRhgvL289?,0");
        try {
            amf.create(sentence(s));
            fail();
        } catch (IllegalStateException e) {
            // expected
        }
    }
}
