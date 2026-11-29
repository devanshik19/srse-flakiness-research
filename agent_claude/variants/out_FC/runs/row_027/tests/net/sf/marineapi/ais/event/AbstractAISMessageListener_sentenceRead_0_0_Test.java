package net.sf.marineapi.ais.event;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class AbstractAISMessageListener_sentenceRead_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();

    private final AISSentence AIS_01 = (AISSentence) sf.createParser("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
    private final AISSentence AIS_05_1 = (AISSentence) sf.createParser("!AIVDM,2,1,3,B,55P5TL01VIaAL@7WKO@mBplU@<PDhh000000001S;AJ::4A80?4i@E53,0*3E");
    private final AISSentence AIS_05_2 = (AISSentence) sf.createParser("!AIVDM,2,2,3,B,1@0000000000000,2*55");

    private static String withChecksum(String body) {
        int sum = 0;
        for (int i = 1; i < body.length(); i++) {
            sum ^= body.charAt(i);
        }
        return body + "*" + String.format("%02X", sum);
    }

    static class Listener<T extends AISMessage> extends AbstractAISMessageListener<T> {
        final List<T> received = new ArrayList<>();
        Listener(Class<T> c) { super(c); }
        @Override
        public void onMessage(T msg) { received.add(msg); }
    }

    @Test
    public void singleSentenceMatchingType() {
        Listener<AISMessage01> l = new Listener<>(AISMessage01.class);
        l.sentenceRead(AIS_01);
        assertEquals(1, l.received.size());
    }

    @Test
    public void singleSentenceBaseType() {
        Listener<AISMessage> l = new Listener<>(AISMessage.class);
        l.sentenceRead(AIS_01);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(2, l.received.size());
    }

    @Test
    public void nonMatchingType() {
        Listener<AISMessage05> l = new Listener<>(AISMessage05.class);
        l.sentenceRead(AIS_01);
        assertTrue(l.received.isEmpty());
    }

    @Test
    public void multiFragment() {
        Listener<AISMessage05> l = new Listener<>(AISMessage05.class);
        l.sentenceRead(AIS_05_1);
        assertTrue(l.received.isEmpty());
        l.sentenceRead(AIS_05_2);
        assertEquals(1, l.received.size());
    }

    @Test
    public void incorrectOrderIgnored() {
        Listener<AISMessage05> l = new Listener<>(AISMessage05.class);
        l.sentenceRead(AIS_05_2);
        assertTrue(l.received.isEmpty());
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(1, l.received.size());
    }

    @Test
    public void firstFragmentClearsQueue() {
        Listener<AISMessage05> l = new Listener<>(AISMessage05.class);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(1, l.received.size());
    }

    @Test
    public void unsupportedMessageTypeIgnored() {
        AISSentence s = (AISSentence) sf.createParser(
                withChecksum("!AIVDM,1,1,,A,63aEOK?P00PD2wVMdLDRhgvL289?,0"));
        Listener<AISMessage> l = new Listener<>(AISMessage.class);
        l.sentenceRead(s);
        assertTrue(l.received.isEmpty());
        l.sentenceRead(AIS_01);
        assertEquals(1, l.received.size());
    }
}
