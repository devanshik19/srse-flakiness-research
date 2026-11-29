package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;
import net.sf.marineapi.nmea.sentence.Checksum;

import org.junit.Before;
import org.junit.Test;

public class AISMessageFactory_create_0_0_Test {

    private SentenceFactory sf;
    private AISMessageFactory amf;

    @Before
    public void setUp() {
        sf = SentenceFactory.getInstance();
        amf = AISMessageFactory.getInstance();
    }

    private AISSentence s(String nmea) {
        return (AISSentence) sf.createParser(nmea);
    }

    private AISSentence single(String payload, int fill) {
        return s(Checksum.add("!AIVDM,1,1,,A," + payload + "," + fill));
    }

    @Test
    public void testCreateSingle() {
        AISMessage msg = amf.create(s("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26"));
        assertTrue(msg instanceof AISMessage01);
        assertEquals(1, msg.getMessageType());
    }

    @Test
    public void testCreateTwoFragments() {
        AISMessage msg = amf.create(
                s("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09"),
                s("!AIVDM,2,2,9,B,888888888888880,2*2E"));
        assertTrue(msg instanceof AISMessage05);
        assertEquals(5, msg.getMessageType());
    }

    @Test
    public void testIncorrectOrder() {
        try {
            amf.create(s("!AIVDM,2,2,9,B,888888888888880,2*2E"),
                    s("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09"));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("Incorrect order of AIS sentences", e.getMessage());
        }
    }

    @Test
    public void testUnsupportedType() {
        try {
            amf.create(single("63aEOK?P00PD2wVMdLDRhgvL289?", 0));
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @Test
    public void testConstructorFailure() {
        try {
            amf.create(single("13aE", 0));
            fail();
        } catch (IllegalStateException e) {
            // expected
        }
    }
}
