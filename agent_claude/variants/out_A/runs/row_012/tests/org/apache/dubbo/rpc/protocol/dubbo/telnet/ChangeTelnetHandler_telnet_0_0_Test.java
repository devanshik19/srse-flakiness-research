package org.apache.dubbo.rpc.protocol.dubbo.telnet;

import org.apache.dubbo.common.URL;
import org.apache.dubbo.remoting.Channel;
import org.apache.dubbo.rpc.Exporter;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.protocol.dubbo.DubboProtocol;
import org.apache.dubbo.rpc.protocol.dubbo.support.DemoService;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ChangeTelnetHandler_telnet_0_0_Test {

    private static final String KEY = "ChangeTelnetHandler_telnet_0_0_Test_key";
    private ChangeTelnetHandler handler;
    private Channel channel;
    private Map<String, Exporter<?>> exporterMap;

    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        handler = new ChangeTelnetHandler();
        channel = mock(Channel.class);
        Method m = DubboProtocol.class.getDeclaredMethod("getExporterMap");
        m.setAccessible(true);
        exporterMap = (Map<String, Exporter<?>>) m.invoke(DubboProtocol.getDubboProtocol());
    }

    @After
    public void tearDown() {
        exporterMap.remove(KEY);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void registerExporter() {
        Invoker invoker = mock(Invoker.class);
        when(invoker.getInterface()).thenReturn(DemoService.class);
        when(invoker.getUrl()).thenReturn(URL.valueOf("dubbo://127.0.0.1:20884/demoPathX"));
        Exporter exporter = mock(Exporter.class);
        when(exporter.getInvoker()).thenReturn(invoker);
        exporterMap.put(KEY, exporter);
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
        when(channel.getAttribute(ChangeTelnetHandler.SERVICE_KEY)).thenReturn("Foo");
        assertEquals("Cancelled default service Foo.", handler.telnet(channel, "/"));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testCancelDotDot() {
        assertEquals("Cancelled default service null.", handler.telnet(channel, ".."));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testSimpleName() {
        registerExporter();
        assertEquals("Used the DemoService as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "DemoService"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "DemoService");
    }

    @Test
    public void testFullName() {
        registerExporter();
        String name = DemoService.class.getName();
        assertEquals("Used the " + name + " as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, name));
    }

    @Test
    public void testPath() {
        registerExporter();
        assertEquals("Used the demoPathX as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "demoPathX"));
    }

    @Test
    public void testNotFoundWithExporter() {
        registerExporter();
        assertEquals("No such service nothingHere", handler.telnet(channel, "nothingHere"));
        verify(channel, never()).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "nothingHere");
    }

    @Test
    public void testNotFoundNoExporter() {
        assertEquals("No such service nothingHere2", handler.telnet(channel, "nothingHere2"));
    }
}
