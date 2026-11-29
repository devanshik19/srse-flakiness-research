package org.apache.dubbo.rpc.protocol.dubbo.telnet;

import org.apache.dubbo.common.URL;
import org.apache.dubbo.remoting.Channel;
import org.apache.dubbo.rpc.Exporter;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.protocol.AbstractProtocol;
import org.apache.dubbo.rpc.protocol.dubbo.DubboProtocol;
import org.apache.dubbo.rpc.protocol.dubbo.support.DemoService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ChangeTelnetHandler_telnet_0_0_Test {

    private ChangeTelnetHandler handler;
    private Channel channel;
    private Map<String, Exporter<?>> exporterMap;
    private final List<String> addedKeys = new ArrayList<>();

    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        handler = new ChangeTelnetHandler();
        channel = mock(Channel.class);
        Field f = AbstractProtocol.class.getDeclaredField("exporterMap");
        f.setAccessible(true);
        exporterMap = (Map<String, Exporter<?>>) f.get(DubboProtocol.getDubboProtocol());
    }

    @After
    public void tearDown() {
        for (String k : addedKeys) {
            exporterMap.remove(k);
        }
        addedKeys.clear();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void addExporter(Class<?> iface, String url) {
        Invoker invoker = mock(Invoker.class);
        when(invoker.getInterface()).thenReturn(iface);
        when(invoker.getUrl()).thenReturn(URL.valueOf(url));
        Exporter exporter = mock(Exporter.class);
        when(exporter.getInvoker()).thenReturn(invoker);
        String key = "ChangeTelnetHandler_telnet_0_0_Test_" + System.nanoTime() + "_" + addedKeys.size();
        addedKeys.add(key);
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
        when(channel.getAttribute(ChangeTelnetHandler.SERVICE_KEY)).thenReturn(null);
        assertEquals("Cancelled default service null.", handler.telnet(channel, ".."));
        verify(channel).removeAttribute(ChangeTelnetHandler.SERVICE_KEY);
    }

    @Test
    public void testSimpleName() {
        addExporter(DemoService.class, "dubbo://127.0.0.1:20884/xyzPathA");
        assertEquals("Used the DemoService as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "DemoService"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "DemoService");
    }

    @Test
    public void testFullName() {
        addExporter(DemoService.class, "dubbo://127.0.0.1:20884/xyzPathB");
        String name = DemoService.class.getName();
        assertEquals("Used the " + name + " as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, name));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, name);
    }

    @Test
    public void testPath() {
        addExporter(Runnable.class, "dubbo://127.0.0.1:20884/uniqueChangePath");
        addExporter(DemoService.class, "dubbo://127.0.0.1:20884/uniqueChangePath2");
        assertEquals("Used the uniqueChangePath2 as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "uniqueChangePath2"));
    }

    @Test
    public void testNotFound() {
        addExporter(DemoService.class, "dubbo://127.0.0.1:20884/xyzPathC");
        assertEquals("No such service noSuchServiceXyz", handler.telnet(channel, "noSuchServiceXyz"));
        verify(channel, never()).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "noSuchServiceXyz");
    }
}
