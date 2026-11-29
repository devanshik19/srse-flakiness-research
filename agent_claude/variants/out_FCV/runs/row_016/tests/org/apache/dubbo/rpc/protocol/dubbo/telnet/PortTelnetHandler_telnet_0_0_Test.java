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

    private ExchangeServer server(int port, ExchangeChannel... channels) {
        ExchangeServer s = mock(ExchangeServer.class);
        when(s.getUrl()).thenReturn(URL.valueOf("dubbo://127.0.0.1:" + port + "/demo"));
        when(s.getExchangeChannels()).thenReturn(new ArrayList<>(Arrays.asList(channels)));
        return s;
    }

    private ExchangeChannel channel(int remote, int local) {
        ExchangeChannel c = mock(ExchangeChannel.class);
        when(c.getRemoteAddress()).thenReturn(new InetSocketAddress("127.0.0.1", remote));
        when(c.getLocalAddress()).thenReturn(new InetSocketAddress("127.0.0.1", local));
        return c;
    }

    @Test
    public void testIllegalPort() {
        assertEquals("Illegal port a, must be integer.", handler.telnet(null, "a"));
    }

    @Test
    public void testEmptyNoServers() {
        assertEquals("", handler.telnet(null, ""));
    }

    @Test
    public void testListPorts() {
        serverMap.put("a", server(30001));
        serverMap.put("b", server(30002));
        String r = handler.telnet(null, "");
        String[] lines = r.split("\r\n");
        assertEquals(2, lines.length);
        Arrays.sort(lines);
        assertEquals("30001", lines[0]);
        assertEquals("30002", lines[1]);
    }

    @Test
    public void testListDetail() {
        serverMap.put("a", server(30001));
        serverMap.put("b", server(30002));
        String[] lines = handler.telnet(null, "-l").split("\r\n");
        Arrays.sort(lines);
        assertEquals("dubbo://127.0.0.1:30001", lines[0]);
        assertEquals("dubbo://127.0.0.1:30002", lines[1]);
    }

    @Test
    public void testNoSuchPort() {
        serverMap.put("a", server(30001));
        assertEquals("No such port 30009", handler.telnet(null, "30009"));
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
}
