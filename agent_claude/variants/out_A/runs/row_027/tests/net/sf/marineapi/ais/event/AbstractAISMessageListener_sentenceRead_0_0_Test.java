package net.sf.marineapi.ais.event;

import java.util.ArrayList;
import java.util.List;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;
import net.sf.marineapi.nmea.sentence.Checksum;
import org.junit.Test;

import static org.junit.Assert.*;

public class AbstractAISMessageListener_sentenceRead_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();

    private AISSentence s(String nmea) {
        return (AISSentence) sf.createParser(nmea);
    }

    private final String AIS_01 = "!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26";
    private final String AIS_05_1 = "!AIVDM,2,1,3,B,55P5TL01VIaAL@7WKO@mBplU@<PDhh000000001S;AJ::4A80?4i@E53,0*3E";
    private final String AIS_05_2 = "!AIVDM,2,2,3,B,1@0000000000000,2*55";

    static class Listener<T extends AISMessage> extends AbstractAISMessageListener<T> {
        final List<T> received = new ArrayList<>();
        Listener(Class<T> c) { super(c); }
        @Override
        public void onMessage(T msg) { received.add(msg); }
    }

    @Test
    public void singleFragmentMatchingType() {
        Listener<AISMessage01> l = new Listener<>(AISMessage01.class);
        l.sentenceRead(s(AIS_01));
        assertEquals(1, l.received.size());
        assertTrue(l.received.get(0) instanceof AISMessage01);
    }

    @Test
    public void singleFragmentNonMatchingType() {
        Listener<AISMessage05> l = new Listener<>(AISMessage05.class);
        l.sentenceRead(s(AIS_01));
        assertTrue(l.received.isEmpty());
    }

    @Test
    public void generalTypeReceivesAll() {
        Listener<AISMessage> l = new Listener<>(AISMessage.class);
        l.sentenceRead(s(AIS_01));
        l.sentenceRead(s(AIS_05_1));
        l.sentenceRead(s(AIS_05_2));
        assertEquals(2, l.received.size());
    }

    @Test
    public void multiFragment() {
        Listener<AISMessage05> l = new Listener<>(AISMessage05.class);
        l.sentenceRead(s(AIS_05_1));
        assertTrue(l.received.isEmpty());
        l.sentenceRead(s(AIS_05_2));
        assertEquals(1, l.received.size());
    }

    @Test
    public void firstFragmentClearsQueue() {
        Listener<AISMessage05> l = new Listener<>(AISMessage05.class);
        l.sentenceRead(s(AIS_05_1));
        l.sentenceRead(s(AIS_05_1));
        l.sentenceRead(s(AIS_05_2));
        assertEquals(1, l.received.size());
    }

    @Test
    public void wrongOrderIgnored() {
        Listener<AISMessage05> l = new Listener<>(AISMessage05.class);
        l.sentenceRead(s(AIS_05_2));
        l.sentenceRead(s(AIS_05_1));
        assertTrue(l.received.isEmpty());
    }

    @Test
    public void unsupportedTypeIgnored() {
        Listener<AISMessage> l = new Listener<>(AISMessage.class);
        String nmea = Checksum.add("!AIVDM,1,1,,A,63aEOK?P00PD2wVMdLDRhgvL289?,0");
        l.sentenceRead(s(nmea));
        assertTrue(l.received.isEmpty());
    }
}
