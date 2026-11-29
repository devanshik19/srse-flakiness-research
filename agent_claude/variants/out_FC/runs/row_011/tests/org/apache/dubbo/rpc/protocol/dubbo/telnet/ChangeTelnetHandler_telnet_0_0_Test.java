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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

public class ChangeTelnetHandler_telnet_0_0_Test {

    private final ChangeTelnetHandler handler = new ChangeTelnetHandler();
    private Channel channel;
    private Map<String, Exporter<?>> exporterMap;
    private final List<String> addedKeys = new ArrayList<>();

    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        channel = mock(Channel.class);
        Method m = DubboProtocol.class.getDeclaredMethod("getExporterMap");
        m.setAccessible(true);
        exporterMap = (Map<String, Exporter<?>>) m.invoke(DubboProtocol.getDubboProtocol());
    }

    @After
    public void tearDown() {
        for (String k : addedKeys) {
            exporterMap.remove(k);
        }
        addedKeys.clear();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void addExporter(Class<?> itf, String url) {
        Invoker invoker = mock(Invoker.class);
        when(invoker.getInterface()).thenReturn(itf);
        when(invoker.getUrl()).thenReturn(URL.valueOf(url));
        Exporter exporter = mock(Exporter.class);
        when(exporter.getInvoker()).thenReturn(invoker);
        String key = "ChangeTelnetHandler_telnet_0_0_Test-" + System.nanoTime() + "-" + addedKeys.size();
        exporterMap.put(key, exporter);
        addedKeys.add(key);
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
        addExporter(DemoService.class, "dubbo://127.0.0.1:20884/demo");
        assertEquals("Used the DemoService as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "DemoService"));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, "DemoService");
    }

    @Test
    public void testFullName() {
        addExporter(DemoService.class, "dubbo://127.0.0.1:20884/demo");
        String name = DemoService.class.getName();
        assertEquals("Used the " + name + " as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, name));
        verify(channel).setAttribute(ChangeTelnetHandler.SERVICE_KEY, name);
    }

    @Test
    public void testPath() {
        addExporter(DemoService.class, "dubbo://127.0.0.1:20884/demoPathXyz");
        assertEquals("Used the demoPathXyz as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "demoPathXyz"));
    }

    @Test
    public void testFoundAfterNonMatching() {
        addExporter(Runnable.class, "dubbo://127.0.0.1:20884/other");
        addExporter(DemoService.class, "dubbo://127.0.0.1:20884/demoPathAbc");
        assertEquals("Used the demoPathAbc as default.\r\nYou can cancel default service by command: cd /",
                handler.telnet(channel, "demoPathAbc"));
    }

    @Test
    public void testNotFound() {
        addExporter(Runnable.class, "dubbo://127.0.0.1:20884/other");
        assertEquals("No such service NoSuchServiceXyz", handler.telnet(channel, "NoSuchServiceXyz"));
        verify(channel, never()).setAttribute(anyString(), any());
    }
}
