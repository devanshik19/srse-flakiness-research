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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;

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
        when(channel.getAttribute(ChangeTelnetHandler.SERVICE_KEY)).thenReturn("SomeService");
        when(invoker.getInterface()).thenReturn(DemoService.class);
        int port = NetUtils.getAvailablePort();
        when(invoker.getUrl()).thenReturn(URL.valueOf("dubbo://127.0.0.1:" + port + "/demoPath"));
    }

    @After
    public void tearDown() {
        ProtocolUtils.closeAll();
    }

    @Test
    public void testNullMessage() {
        assertEquals("Please input service name, eg: \r\ncd XxxService\r\ncd com.xxx.XxxService",
                handler.telnet(channel, null));
    }

    @Test
    public void testEmptyMessage() {
        assertEquals("Please input service name, eg: \r\ncd XxxService\r\ncd com.xxx.XxxService",
                handler.telnet(channel, ""));
    }

    @Test
    public void testCancelSlash() {
        assertEquals("Cancelled default service SomeService.", handler.telnet(channel, "/"));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testCancelDotDot() {
        assertEquals("Cancelled default service SomeService.", handler.telnet(channel, ".."));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testNoExporters() {
        assertEquals("No such service demoPath", handler.telnet(channel, "demoPath"));
        verify(channel, never()).setAttribute(anyString(), any());
    }

    @Test
    public void testSimpleName() {
        DubboProtocol.getDubboProtocol().export(invoker);
        assertEquals("Used the DemoService as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "DemoService"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "DemoService");
    }

    @Test
    public void testFullName() {
        DubboProtocol.getDubboProtocol().export(invoker);
        String name = DemoService.class.getName();
        assertEquals("Used the " + name + " as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, name));
    }

    @Test
    public void testPath() {
        DubboProtocol.getDubboProtocol().export(invoker);
        assertEquals("Used the demoPath as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "demoPath"));
    }

    @Test
    public void testExportedButNotMatching() {
        DubboProtocol.getDubboProtocol().export(invoker);
        assertEquals("No such service Unknown", handler.telnet(channel, "Unknown"));
        verify(channel, never()).setAttribute(anyString(), any());
    }
}
