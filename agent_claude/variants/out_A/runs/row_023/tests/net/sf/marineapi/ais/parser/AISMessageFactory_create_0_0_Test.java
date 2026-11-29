package net.sf.marineapi.ais.parser;

import static org.junit.Assert.*;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;

import org.junit.Test;

public class AISMessageFactory_create_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();
    private final AISMessageFactory amf = AISMessageFactory.getInstance();

    private AISSentence build(String body) {
        int sum = 0;
        for (char c : body.toCharArray()) {
            sum ^= c;
        }
        return (AISSentence) sf.createParser(String.format("!%s*%02X", body, sum));
    }

    @Test
    public void testSingleton() {
        assertSame(amf, AISMessageFactory.getInstance());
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
        AISSentence a = (AISSentence) sf.createParser("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence b = (AISSentence) sf.createParser("!AIVDM,2,2,9,B,888888888888880,2*2E");
        AISMessage msg = amf.create(a, b);
        assertTrue(msg instanceof AISMessage05);
        assertEquals(5, msg.getMessageType());
    }

    @Test
    public void testNoParser() {
        AISSentence s = build("AIVDM,1,1,,A,6000000000000000000000000000,0");
        try {
            amf.create(s);
            fail();
        } catch (IllegalArgumentException e) {
            assertEquals("no parser for message type 6", e.getMessage());
        }
    }

    @Test
    public void testConstructorFails() {
        AISSentence s = build("AIVDM,1,1,,A,1000,0");
        try {
            amf.create(s);
            fail();
        } catch (IllegalStateException e) {
            assertTrue(e.getCause() instanceof IllegalArgumentException);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void testIncorrectOrder() {
        AISSentence a = (AISSentence) sf.createParser("!AIVDM,2,1,9,B,53nFBv01SJ<thHp6220H4heHTf2222222222221?50:454o<`9QSlUDp,0*09");
        AISSentence b = (AISSentence) sf.createParser("!AIVDM,2,2,9,B,888888888888880,2*2E");
        amf.create(b, a);
    }
}
