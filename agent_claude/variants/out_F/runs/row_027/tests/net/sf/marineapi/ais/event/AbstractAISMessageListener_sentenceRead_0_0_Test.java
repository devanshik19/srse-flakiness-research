package net.sf.marineapi.ais.event;

import net.sf.marineapi.ais.message.AISMessage;
import net.sf.marineapi.ais.message.AISMessage01;
import net.sf.marineapi.ais.message.AISMessage05;
import net.sf.marineapi.nmea.parser.SentenceFactory;
import net.sf.marineapi.nmea.sentence.AISSentence;
import org.junit.Test;

import static org.junit.Assert.*;

public class AbstractAISMessageListener_sentenceRead_0_0_Test {

    private final SentenceFactory sf = SentenceFactory.getInstance();
    private final AISSentence AIS_01 = (AISSentence) sf.createParser("!AIVDM,1,1,,A,13aEOK?P00PD2wVMdLDRhgvL289?,0*26");
    private final AISSentence AIS_05_1 = (AISSentence) sf.createParser("!AIVDM,2,1,3,B,55P5TL01VIaAL@7WKO@mBplU@<PDhh000000001S;AJ::4A80?4i@E53,0*3E");
    private final AISSentence AIS_05_2 = (AISSentence) sf.createParser("!AIVDM,2,2,3,B,1@0000000000000,2*55");

    static class L01 extends AbstractAISMessageListener<AISMessage01> {
        AISMessage01 received; int count;
        @Override public void onMessage(AISMessage01 msg) { received = msg; count++; }
    }

    static class L05 extends AbstractAISMessageListener<AISMessage05> {
        AISMessage05 received; int count;
        @Override public void onMessage(AISMessage05 msg) { received = msg; count++; }
    }

    static class LAny extends AbstractAISMessageListener<AISMessage> {
        AISMessage received; int count;
        LAny() { super(AISMessage.class); }
        @Override public void onMessage(AISMessage msg) { received = msg; count++; }
    }

    private AISSentence fake(String header, String payload) {
        String nmea = net.sf.marineapi.nmea.sentence.Checksum.add("!AIVDM," + header + "," + payload + ",0");
        return (AISSentence) sf.createParser(nmea);
    }

    @Test
    public void singleFragmentMatchingType() {
        L01 l = new L01();
        l.sentenceRead(AIS_01);
        assertNotNull(l.received);
        assertEquals(1, l.count);
        assertEquals(1, l.received.getMessageType());
    }

    @Test
    public void singleFragmentNonMatchingType() {
        L05 l = new L05();
        l.sentenceRead(AIS_01);
        assertNull(l.received);
    }

    @Test
    public void superTypeListenerReceivesAll() {
        LAny l = new LAny();
        l.sentenceRead(AIS_01);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(2, l.count);
        assertTrue(l.received instanceof AISMessage05);
    }

    @Test
    public void multiFragment() {
        L05 l = new L05();
        l.sentenceRead(AIS_05_1);
        assertNull(l.received);
        l.sentenceRead(AIS_05_2);
        assertNotNull(l.received);
        assertEquals(1, l.count);
    }

    @Test
    public void firstFragmentClearsQueue() {
        L05 l = new L05();
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_1);
        l.sentenceRead(AIS_05_2);
        assertEquals(1, l.count);
    }

    @Test
    public void wrongOrderIgnored() {
        L05 l = new L05();
        l.sentenceRead(AIS_05_2);
        assertNull(l.received);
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
        assertNull(l.received);
    }

    @Test
    public void unsupportedMessageTypeIgnored() {
        LAny l = new LAny();
        l.sentenceRead(fake("1,1,,A", "6000000000000000000000000000"));
        assertNull(l.received);
    }

    @Test
    public void middleFragmentNotLast() {
        LAny l = new LAny();
        l.sentenceRead(fake("3,2,5,A", "13aEOK?P00PD2wVMdLDRhgvL289?"));
        assertNull(l.received);
    }
}
