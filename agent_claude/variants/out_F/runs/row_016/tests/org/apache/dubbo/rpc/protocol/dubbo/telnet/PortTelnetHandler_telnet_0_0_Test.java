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

    private ExchangeServer server(int port, ExchangeChannel... channels) {
        ExchangeServer s = mock(ExchangeServer.class);
        when(s.getUrl()).thenReturn(URL.valueOf("dubbo://127.0.0.1:" + port + "/demo"));
        List<ExchangeChannel> list = new ArrayList<>(Arrays.asList(channels));
        when(s.getExchangeChannels()).thenReturn(list);
        return s;
    }

    private ExchangeChannel channel(int remotePort, int localPort) {
        ExchangeChannel c = mock(ExchangeChannel.class);
        when(c.getRemoteAddress()).thenReturn(new InetSocketAddress("127.0.0.1", remotePort));
        when(c.getLocalAddress()).thenReturn(new InetSocketAddress("127.0.0.1", localPort));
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
        serverMap.put("a", server(30001));
        serverMap.put("b", server(30002));
        String result = handler.telnet(null, "");
        String[] parts = result.split("\r\n");
        assertEquals(2, parts.length);
        List<String> l = Arrays.asList(parts);
        Collections.sort(l);
        assertEquals(Arrays.asList("30001", "30002"), l);
    }

    @Test
    public void testListPortsDetail() {
        serverMap.put("a", server(30001));
        serverMap.put("b", server(30002));
        String result = handler.telnet(null, "-l");
        List<String> l = Arrays.asList(result.split("\r\n"));
        Collections.sort(l);
        assertEquals(Arrays.asList("dubbo://127.0.0.1:30001", "dubbo://127.0.0.1:30002"), l);
    }

    @Test
    public void testNoSuchPort() {
        serverMap.put("a", server(30001));
        assertEquals("No such port 30005", handler.telnet(null, "30005"));
        assertEquals("No such port 30005", handler.telnet(null, "-l 30005"));
    }

    @Test
    public void testNoSuchPortNoServers() {
        assertEquals("No such port 30005", handler.telnet(null, "30005"));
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
        assertEquals("", handler.telnet(null, "30001 -l"));
    }
}
