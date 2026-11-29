package net.sf.marineapi.ais.event;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;
import net.sf.marineapi.nmea.sentence.Checksum;

import org.junit.Test;

public class AbstractAISMessageListener_sentenceRead_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();

    private final AISSentence AIS_01 = (AISSentence) sf.createParser("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
    private final AISSentence AIS_05_1 = (AISSentence) sf.createParser("!AIVDM,2,1,3,B,55P5TL01VIaAL@7WKO@mBplU@<PDhh000000001S;AJ::4A80?4i@E53,0*3E");
    private final AISSentence AIS_05_2 = (AISSentence) sf.createParser("!AIVDM,2,2,3,B,1@0000000000000,2*55");

    static class Collector<T extends AISMessage> extends AbstractAISMessageListener<T> {
        final List<T> received = new ArrayList<>();
        Collector(Class<T> c) { super(c); }
        @Override
        public void onMessage(T msg) { received.add(msg); }
    }

    static class Msg01Listener extends AbstractAISMessageListener<AISMessage01> {
        final List<AISMessage01> received = new ArrayList<>();
        @Override
        public void onMessage(AISMessage01 msg) { received.add(msg); }
    }

    @Test
    public void singleFragmentMatchingType() {
        Msg01Listener l = new Msg01Listener();
        l.sentenceRead(AIS_01);
        assertEquals(1, l.received.size());
        assertNotNull(l.received.get(0));
    }

    @Test
    public void singleFragmentNonMatchingType() {
        Collector<AISMessage05> l = new Collector<>(AISMessage05.class);
        l.sentenceRead(AIS_01);
        assertTrue(l.received.isEmpty());
    }

    @Test
    public void genericAISMessageReceivesAll() {
        Collector<AISMessage> l = new Collector<>(AISMessage.class);
        l.sentenceRead(AIS_01);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(2, l.received.size());
        assertTrue(l.received.get(0) instanceof AISMessage01);
        assertTrue(l.received.get(1) instanceof AISMessage05);
    }

    @Test
    public void multiFragmentMessage() {
        Collector<AISMessage05> l = new Collector<>(AISMessage05.class);
        l.sentenceRead(AIS_05_1);
        assertTrue(l.received.isEmpty());
        l.sentenceRead(AIS_05_2);
        assertEquals(1, l.received.size());
    }

    @Test
    public void firstFragmentClearsQueue() {
        Collector<AISMessage05> l = new Collector<>(AISMessage05.class);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(1, l.received.size());
    }

    @Test
    public void incorrectOrderIgnored() {
        Collector<AISMessage05> l = new Collector<>(AISMessage05.class);
        l.sentenceRead(AIS_05_2);
        l.sentenceRead(AIS_05_1);
        assertTrue(l.received.isEmpty());
    }

    @Test
    public void unsupportedMessageTypeIgnored() {
        AISSentence s = (AISSentence) sf.createParser(
                Checksum.add("!AIVDM,1,1,,A,85Mwp`1Kf3aCnsNvBWLi=wQuNhA5t43N`5nCuI=p<IBfVqnMgPGs,0"));
        Collector<AISMessage> l = new Collector<>(AISMessage.class);
        l.sentenceRead(s);
        assertTrue(l.received.isEmpty());
    }
}
