package net.sf.marineapi.ais.event;

import static org.junit.Assert.*;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;
import net.sf.marineapi.nmea.sentence.Checksum;
import org.junit.Test;

public class AbstractAISMessageListener_sentenceRead_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();

    private AISSentence s(String nmea) {
        return (AISSentence) sf.createParser(Checksum.add(nmea));
    }

    private final AISSentence AIS_01 = s("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
    private final AISSentence AIS_05_1 = s("!AIVDM,2,1,3,B,55P5TL01VIaAL@7WKO@mBplU@<PDhh000000001S;AJ::4A80?4i@E53,0*3E");
    private final AISSentence AIS_05_2 = s("!AIVDM,2,2,3,B,1@0000000000000,2*55");
    private final AISSentence AIS_06 = s("!AIVDM,1,1,,B,6B?n;be:cbapalgc;i6?Ow4,2*4A");

    static class L01 extends AbstractAISMessageListener<AISMessage01> {
        int count; AISMessage01 received;
        public void onMessage(AISMessage01 msg) { count++; received = msg; }
    }

    static class L05 extends AbstractAISMessageListener<AISMessage05> {
        int count; AISMessage05 received;
        public void onMessage(AISMessage05 msg) { count++; received = msg; }
    }

    static class LAny extends AbstractAISMessageListener<AISMessage> {
        int count;
        LAny() { super(AISMessage.class); }
        public void onMessage(AISMessage msg) { count++; }
    }

    @Test
    public void singleMatching() {
        L01 l = new L01();
        l.sentenceRead(AIS_01);
        assertEquals(1, l.count);
        assertNotNull(l.received);
    }

    @Test
    public void singleNonMatchingType() {
        L05 l = new L05();
        l.sentenceRead(AIS_01);
        assertEquals(0, l.count);
    }

    @Test
    public void multiFragment() {
        L05 l = new L05();
        l.sentenceRead(AIS_05_1);
        assertEquals(0, l.count);
        l.sentenceRead(AIS_05_2);
        assertEquals(1, l.count);
    }

    @Test
    public void incorrectOrderIgnored() {
        L05 l = new L05();
        l.sentenceRead(AIS_05_2);
        assertEquals(0, l.count);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(1, l.count);
    }

    @Test
    public void mixedOrderIgnored() {
        L05 l = new L05();
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_01);
        l.sentenceRead(AIS_05_2);
        assertEquals(0, l.count);
    }

    @Test
    public void unsupportedTypeIgnored() {
        LAny l = new LAny();
        l.sentenceRead(AIS_06);
        assertEquals(0, l.count);
        l.sentenceRead(AIS_01);
        assertEquals(1, l.count);
    }

    @Test
    public void supertypeListenerGetsAll() {
        LAny l = new LAny();
        l.sentenceRead(AIS_01);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(2, l.count);
    }
}
