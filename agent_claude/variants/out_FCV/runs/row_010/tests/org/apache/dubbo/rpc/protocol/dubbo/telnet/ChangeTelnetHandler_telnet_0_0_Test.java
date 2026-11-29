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
        exporterMap.remove(KEY);
        exporterMap.remove(KEY2);
    }

    @After
    public void tearDown() {
        if (exporterMap != null) {
            exporterMap.remove(KEY);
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

    private static String used(String s) {
        return "Used the " + s + " as default.\r\nYou can cancel default service by command: cd /";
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
        addExporter(KEY, DemoService.class, "dubbo://127.0.0.1:20884/zzzUniquePath0");
        assertEquals(used("DemoService"), handler.telnet(channel, "DemoService"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "DemoService");
    }

    @Test
    public void testFullName() {
        addExporter(KEY, DemoService.class, "dubbo://127.0.0.1:20884/zzzUniquePath0");
        String name = DemoService.class.getName();
        assertEquals(used(name), handler.telnet(channel, name));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, name);
    }

    @Test
    public void testPath() {
        addExporter(KEY, DemoService.class, "dubbo://127.0.0.1:20884/zzzUniquePath1");
        assertEquals(used("zzzUniquePath1"), handler.telnet(channel, "zzzUniquePath1"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "zzzUniquePath1");
    }

    @Test
    public void testNotFoundWithExporters() {
        addExporter(KEY, DemoService.class, "dubbo://127.0.0.1:20884/zzzUniquePath1");
        addExporter(KEY2, Runnable.class, "dubbo://127.0.0.1:20884/zzzUniquePath2");
        assertEquals("No such service zzzNoSuchService", handler.telnet(channel, "zzzNoSuchService"));
        verify(channel, never()).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "zzzNoSuchService");
    }

    @Test
    public void testNotFound() {
        assertEquals("No such service zzzNoSuchService", handler.telnet(channel, "zzzNoSuchService"));
    }
}
