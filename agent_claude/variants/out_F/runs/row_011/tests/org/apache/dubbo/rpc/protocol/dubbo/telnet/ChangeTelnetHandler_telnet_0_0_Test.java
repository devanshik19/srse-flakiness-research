package org.apache.dubbo.rpc.protocol.dubbo.telnet;

import org.apache.dubbo.common.URL;
import org.apache.dubbo.common.utils.NetUtils;
import org.apache.dubbo.remoting.Channel;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.protocol.dubbo.DubboProtocol;
import org.apache.dubbo.rpc.protocol.dubbo.support.DemoService;
import org.apache.dubbo.rpc.protocol.dubbo.support.ProtocolUtils;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ChangeTelnetHandler_telnet_0_0_Test {

    private ChangeTelnetHandler handler;
    private Channel channel;
    private Invoker<DemoService> invoker;

    @SuppressWarnings("unchecked")
    @Before
    public void setUp() {
        ProtocolUtils.closeAll();
        handler = new ChangeTelnetHandler();
        channel = mock(Channel.class);
        invoker = mock(Invoker.class);
        when(invoker.getInterface()).thenReturn(DemoService.class);
        int port = NetUtils.getAvailablePort();
        when(invoker.getUrl()).thenReturn(URL.valueOf("dubbo://127.0.0.1:" + port + "/somepath"));
    }

    @After
    public void tearDown() {
        ProtocolUtils.closeAll();
    }

    @Test
    public void testNull() {
        assertEquals("Please input service name, eg: \r\ncd XxxService\r\ncd com.xxx.XxxService",
                handler.telnet(channel, null));
    }

    @Test
    public void testEmpty() {
        assertEquals("Please input service name, eg: \r\ncd XxxService\r\ncd com.xxx.XxxService",
                handler.telnet(channel, ""));
    }

    @Test
    public void testCancelSlash() {
        when(channel.getAttribute(ChangeTelnetHandler.SERVICE_KEY)).thenReturn("Foo");
        assertEquals("Cancelled default service Foo.", handler.telnet(channel, "/"));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testCancelDots() {
        assertEquals("Cancelled default service null.", handler.telnet(channel, ".."));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testNotFoundNoExporters() {
        assertEquals("No such service xyz", handler.telnet(channel, "xyz"));
        verify(channel, never()).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "xyz");
    }

    @Test
    public void testNotFoundWithExporter() {
        DubboProtocol.getDubboProtocol().export(invoker);
        assertEquals("No such service xyz", handler.telnet(channel, "xyz"));
    }

    @Test
    public void testFoundSimpleName() {
        DubboProtocol.getDubboProtocol().export(invoker);
        assertEquals("Used the DemoService as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "DemoService"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "DemoService");
    }

    @Test
    public void testFoundName() {
        DubboProtocol.getDubboProtocol().export(invoker);
        String name = DemoService.class.getName();
        assertEquals("Used the " + name + " as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, name));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, name);
    }

    @Test
    public void testFoundPath() {
        DubboProtocol.getDubboProtocol().export(invoker);
        assertEquals("Used the somepath as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "somepath"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "somepath");
    }
}
