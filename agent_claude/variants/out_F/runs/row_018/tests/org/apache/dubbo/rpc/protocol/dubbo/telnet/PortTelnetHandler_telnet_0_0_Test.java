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
import java.util.List;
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
        DubboProtocol protocol = DubboProtocol.getDubboProtocol();
        Field f = DubboProtocol.class.getDeclaredField("serverMap");
        f.setAccessible(true);
        serverMap = (Map<String, ExchangeServer>) f.get(protocol);
        backup = new HashMap<>(serverMap);
        serverMap.clear();
    }

    @After
    public void tearDown() {
        serverMap.clear();
        serverMap.putAll(backup);
    }

    private ExchangeServer server(String key, int port, List<ExchangeChannel> channels) {
        ExchangeServer s = mock(ExchangeServer.class);
        when(s.getUrl()).thenReturn(URL.valueOf("dubbo://127.0.0.1:" + port + "/demo"));
        when(s.getExchangeChannels()).thenReturn(channels);
        serverMap.put(key, s);
        return s;
    }

    private ExchangeChannel channel(int remote, int local) {
        ExchangeChannel c = mock(ExchangeChannel.class);
        when(c.getRemoteAddress()).thenReturn(new InetSocketAddress("127.0.0.1", remote));
        when(c.getLocalAddress()).thenReturn(new InetSocketAddress("127.0.0.1", local));
        return c;
    }

    @Test
    public void testEmptyNoServers() {
        assertEquals("", handler.telnet(null, ""));
    }

    @Test
    public void testListAllPorts() {
        server("a", 30001, Collections.<ExchangeChannel>emptyList());
        server("b", 30002, Collections.<ExchangeChannel>emptyList());
        String r = handler.telnet(null, "");
        assertEquals(true, r.contains("30001"));
        assertEquals(true, r.contains("30002"));
        assertEquals(true, r.contains("\r\n"));
    }

    @Test
    public void testListDetail() {
        server("a", 30001, Collections.<ExchangeChannel>emptyList());
        server("b", 30002, Collections.<ExchangeChannel>emptyList());
        String r = handler.telnet(null, "-l");
        assertEquals(true, r.contains("dubbo://127.0.0.1:30001"));
        assertEquals(true, r.contains("dubbo://127.0.0.1:30002"));
        assertEquals(true, r.contains("\r\n"));
    }

    @Test
    public void testIllegalPort() {
        assertEquals("Illegal port a, must be integer.", handler.telnet(null, "a"));
        assertEquals("Illegal port x, must be integer.", handler.telnet(null, "-l x"));
    }

    @Test
    public void testNoSuchPort() {
        server("a", 30001, Collections.<ExchangeChannel>emptyList());
        assertEquals("No such port 30009", handler.telnet(null, "-l 30009"));
        assertEquals("No such port 30009", handler.telnet(null, "30009"));
    }

    @Test
    public void testPortChannels() {
        server("a", 30005, Collections.<ExchangeChannel>emptyList());
        List<ExchangeChannel> chs = new ArrayList<>(Arrays.asList(channel(40001, 30001), channel(40002, 30001)));
        server("b", 30001, chs);
        String r = handler.telnet(null, "30001");
        assertEquals("/127.0.0.1:40001\r\n/127.0.0.1:40002", r);
    }

    @Test
    public void testPortChannelsDetail() {
        List<ExchangeChannel> chs = new ArrayList<>(Arrays.asList(channel(40001, 30001), channel(40002, 30001)));
        server("b", 30001, chs);
        String r = handler.telnet(null, "-l 30001");
        assertEquals("/127.0.0.1:40001 -> /127.0.0.1:30001\r\n/127.0.0.1:40002 -> /127.0.0.1:30001", r);
    }

    @Test
    public void testPortNoChannels() {
        server("b", 30001, Collections.<ExchangeChannel>emptyList());
        assertEquals("", handler.telnet(null, "30001"));
    }
}
