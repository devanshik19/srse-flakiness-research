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
    private Map<String, ExchangeServer> saved;

    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        DubboProtocol protocol = DubboProtocol.getDubboProtocol();
        Field f = DubboProtocol.class.getDeclaredField("serverMap");
        f.setAccessible(true);
        serverMap = (Map<String, ExchangeServer>) f.get(protocol);
        saved = new HashMap<>(serverMap);
        serverMap.clear();
    }

    @After
    public void tearDown() {
        serverMap.clear();
        serverMap.putAll(saved);
    }

    private ExchangeServer server(String url, ExchangeChannel... channels) {
        ExchangeServer s = mock(ExchangeServer.class);
        when(s.getUrl()).thenReturn(URL.valueOf(url));
        when(s.getExchangeChannels()).thenReturn(new ArrayList<>(Arrays.asList(channels)));
        return s;
    }

    private ExchangeChannel channel(int remote, int local) {
        ExchangeChannel c = mock(ExchangeChannel.class);
        when(c.getRemoteAddress()).thenReturn(InetSocketAddress.createUnresolved("r", remote));
        when(c.getLocalAddress()).thenReturn(InetSocketAddress.createUnresolved("l", local));
        return c;
    }

    @Test
    public void testIllegalPort() {
        assertEquals("Illegal port a, must be integer.", handler.telnet(null, "a"));
        assertEquals("Illegal port x, must be integer.", handler.telnet(null, "-l x"));
    }

    @Test
    public void testEmptyNoServers() {
        assertEquals("", handler.telnet(null, ""));
        assertEquals("", handler.telnet(null, "-l"));
    }

    @Test
    public void testListPorts() {
        serverMap.put("a", server("dubbo://127.0.0.1:30001/demo"));
        serverMap.put("b", server("dubbo://127.0.0.1:30002/demo"));
        String r = handler.telnet(null, "");
        assertEquals(2, r.split("\r\n").length);
        assertEquals(true, r.contains("30001") && r.contains("30002"));
    }

    @Test
    public void testListDetail() {
        serverMap.put("a", server("dubbo://127.0.0.1:30001/demo"));
        serverMap.put("b", server("dubbo://127.0.0.1:30002/demo"));
        String r = handler.telnet(null, "-l");
        assertEquals(true, r.contains("dubbo://127.0.0.1:30001"));
        assertEquals(true, r.contains("dubbo://127.0.0.1:30002"));
        assertEquals(true, r.contains("\r\n"));
    }

    @Test
    public void testNoSuchPort() {
        serverMap.put("a", server("dubbo://127.0.0.1:30001/demo"));
        assertEquals("No such port 30009", handler.telnet(null, "30009"));
        assertEquals("No such port 30009", handler.telnet(null, "-l 30009"));
    }

    @Test
    public void testPortChannels() {
        ExchangeChannel c1 = channel(1001, 30001);
        ExchangeChannel c2 = channel(1002, 30001);
        serverMap.put("x", server("dubbo://127.0.0.1:30000/demo"));
        serverMap.put("a", server("dubbo://127.0.0.1:30001/demo", c1, c2));
        String r = handler.telnet(null, "30001");
        assertEquals(c1.getRemoteAddress() + "\r\n" + c2.getRemoteAddress(), r);
        String d = handler.telnet(null, "-l 30001");
        assertEquals(c1.getRemoteAddress() + " -> " + c1.getLocalAddress() + "\r\n"
                + c2.getRemoteAddress() + " -> " + c2.getLocalAddress(), d);
    }

    @Test
    public void testPortNoChannels() {
        serverMap.put("a", server("dubbo://127.0.0.1:30001/demo"));
        assertEquals("", handler.telnet(null, "30001"));
    }
}
