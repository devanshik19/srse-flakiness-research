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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

public class ChangeTelnetHandler_telnet_0_0_Test {

    private static final String KEY1 = "ChangeTelnetHandler_telnet_0_0_Test_key1";
    private static final String KEY2 = "ChangeTelnetHandler_telnet_0_0_Test_key2";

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
        if (exporterMap != null) {
            exporterMap.remove(KEY1);
            exporterMap.remove(KEY2);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void addExporter(String key, Class<?> iface, String url) {
        Invoker invoker = mock(Invoker.class);
        when(invoker.getInterface()).thenReturn(iface);
        when(invoker.getUrl()).thenReturn(URL.valueOf(url));
        Exporter exporter = mock(Exporter.class);
        when(exporter.getInvoker()).thenReturn(invoker);
        exporterMap.put(key, exporter);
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
        when(channel.getAttribute(ChangeTelnetHandler.SERVICE_KEY)).thenReturn("DemoService");
        assertEquals("Cancelled default service DemoService.", handler.telnet(channel, "/"));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testCancelDotDot() {
        assertEquals("Cancelled default service null.", handler.telnet(channel, ".."));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testSimpleName() {
        addExporter(KEY1, DemoService.class, "dubbo://127.0.0.1:20999/somePath");
        assertEquals("Used the DemoService as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "DemoService"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "DemoService");
    }

    @Test
    public void testFullName() {
        addExporter(KEY1, DemoService.class, "dubbo://127.0.0.1:20999/somePath");
        String name = DemoService.class.getName();
        assertEquals("Used the " + name + " as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, name));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, name);
    }

    @Test
    public void testPath() {
        addExporter(KEY1, DemoService.class, "dubbo://127.0.0.1:20999/myDemoPath");
        assertEquals("Used the myDemoPath as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "myDemoPath"));
    }

    @Test
    public void testNotFoundWithExporters() {
        addExporter(KEY1, DemoService.class, "dubbo://127.0.0.1:20999/a");
        addExporter(KEY2, Runnable.class, "dubbo://127.0.0.1:20999/b");
        assertEquals("No such service nothingHere", handler.telnet(channel, "nothingHere"));
        verify(channel, never()).setAttribute(anyString(), any());
    }

    @Test
    public void testNotFoundNoExporters() {
        assertEquals("No such service zzzUnknownService", handler.telnet(channel, "zzzUnknownService"));
    }
}
