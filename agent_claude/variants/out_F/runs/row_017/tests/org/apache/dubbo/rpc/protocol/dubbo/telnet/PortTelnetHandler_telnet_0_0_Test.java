package org.apache.dubbo.rpc.protocol.dubbo.telnet;

import org.apache.dubbo.common.URL;
import org.apache.dubbo.remoting.exchange.ExchangeChannel;
import org.apache.dubbo.remoting.exchange.ExchangeServer;
import org.apache.dubbo.rpc.protocol.dubbo.DubboProtocol;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PortTelnetHandler_telnet_0_0_Test {

    private PortTelnetHandler handler = new PortTelnetHandler();
    private Map<String, ExchangeServer> serverMap;
    private Map<String, ExchangeServer> backup;

    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        Field f = DubboProtocol.class.getDeclaredField("serverMap");
        f.setAccessible(true);
        serverMap = (Map<String, ExchangeServer>) f.get(DubboProtocol.getDubboProtocol());
        backup = new HashMap<>(serverMap);
        serverMap.clear();
    }

    @After
    public void tearDown() {
        serverMap.clear();
        serverMap.putAll(backup);
    }

    private ExchangeChannel channel(int rport, int lport) {
        ExchangeChannel c = mock(ExchangeChannel.class);
        when(c.getRemoteAddress()).thenReturn(new InetSocketAddress("127.0.0.1", rport));
        when(c.getLocalAddress()).thenReturn(new InetSocketAddress("127.0.0.1", lport));
        return c;
    }

    private ExchangeServer server(int port, ExchangeChannel... chs) {
        ExchangeServer s = mock(ExchangeServer.class);
        when(s.getUrl()).thenReturn(URL.valueOf("dubbo://127.0.0.1:" + port + "/demo"));
        when(s.getExchangeChannels()).thenReturn(new ArrayList<>(Arrays.asList(chs)));
        return s;
    }

    @Test
    public void testIllegalPort() {
        assertEquals("Illegal port a, must be integer.", handler.telnet(null, "a"));
        assertEquals("Illegal port x, must be integer.", handler.telnet(null, "-l x"));
    }

    @Test
    public void testNoServers() {
        assertEquals("", handler.telnet(null, ""));
        assertEquals("", handler.telnet(null, "-l"));
        assertEquals("No such port 20880", handler.telnet(null, "20880"));
    }

    @Test
    public void testListPorts() {
        serverMap.put("a", server(30001));
        serverMap.put("b", server(30002));
        String r = handler.telnet(null, "");
        assertEquals(2, r.split("\r\n").length);
        org.junit.Assert.assertTrue(r.contains("30001") && r.contains("30002"));
    }

    @Test
    public void testListPortsDetail() {
        serverMap.put("a", server(30001));
        serverMap.put("b", server(30002));
        String r = handler.telnet(null, "-l");
        org.junit.Assert.assertTrue(r.contains("dubbo://127.0.0.1:30001"));
        org.junit.Assert.assertTrue(r.contains("dubbo://127.0.0.1:30002"));
        org.junit.Assert.assertTrue(r.contains("\r\n"));
    }

    @Test
    public void testPortChannels() {
        serverMap.put("b", server(30002));
        serverMap.put("a", server(30001, channel(40001, 30001), channel(40002, 30001)));
        String r = handler.telnet(null, "30001");
        assertEquals("/127.0.0.1:40001\r\n/127.0.0.1:40002", r);
    }

    @Test
    public void testPortChannelsDetail() {
        serverMap.put("a", server(30001, channel(40001, 30001), channel(40002, 30001)));
        String r = handler.telnet(null, "-l 30001");
        assertEquals("/127.0.0.1:40001 -> /127.0.0.1:30001\r\n/127.0.0.1:40002 -> /127.0.0.1:30001", r);
    }

    @Test
    public void testPortNoChannels() {
        serverMap.put("a", server(30001));
        assertEquals("", handler.telnet(null, "30001"));
    }

    @Test
    public void testNoSuchPort() {
        serverMap.put("a", server(30001));
        assertEquals("No such port 30005", handler.telnet(null, "30005 -l"));
    }
}
