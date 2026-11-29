package org.jboss.as.naming;

import static org.junit.Assert.*;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import javax.naming.CannotProceedException;
import javax.naming.CompositeName;
import javax.naming.NameNotFoundException;
import javax.naming.NamingException;
import javax.naming.Reference;
import javax.naming.StringRefAddr;
import javax.naming.spi.ResolveResult;

import org.jboss.msc.service.ServiceController;
import org.jboss.msc.service.ServiceName;
import org.jboss.msc.service.ServiceRegistry;
import org.junit.Before;
import org.junit.Test;

public class ServiceBasedNamingStore_lookup_0_0_Test {

    private final Map<ServiceName, Object> values = new HashMap<ServiceName, Object>();
    private ServiceBasedNamingStore store;
    private static final ServiceName BASE = ServiceName.of("testbase");

    private static final Object THROW_ISE = new Object();
    private static final Object THROW_RTE = new Object();
    private static final Object THROW_SEC = new Object();

    @Before
    public void setUp() {
        values.clear();
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceRegistry.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if (method.getName().equals("getService")) {
                            ServiceName sn = (ServiceName) args[0];
                            if (!values.containsKey(sn)) {
                                return null;
                            }
                            return controller(values.get(sn));
                        }
                        if (method.getName().equals("hashCode")) return 1;
                        if (method.getName().equals("equals")) return proxy == args[0];
                        return null;
                    }
                });
        store = new ServiceBasedNamingStore(registry, BASE);
    }

    private ServiceController<?> controller(final Object value) {
        return (ServiceController<?>) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceController.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if (method.getName().equals("getValue")) {
                            if (value == THROW_ISE) throw new IllegalStateException("ise");
                            if (value == THROW_RTE) throw new RuntimeException("rte");
                            if (value == THROW_SEC) throw new SecurityException("sec");
                            return value;
                        }
                        if (method.getName().equals("hashCode")) return 1;
                        if (method.getName().equals("equals")) return proxy == args[0];
                        return null;
                    }
                });
    }

    private void bind(String name, Object value) {
        ServiceName sn = BASE.append(name.split("/"));
        values.put(sn, value);
        store.add(sn);
    }

    @Test
    public void testEmptyName() throws Exception {
        Object o = store.lookup(new CompositeName());
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testDirectValue() throws Exception {
        bind("a", "value");
        assertEquals("value", store.lookup(new CompositeName("a")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        bind("a", new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return new ManagedReference() {
                    public void release() {
                    }

                    public Object getInstance() {
                        return "inst";
                    }
                };
            }
        });
        assertEquals("inst", store.lookup(new CompositeName("a")));
    }

    @Test
    public void testManagedReferenceFactoryNullReference() throws Exception {
        bind("a", new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return null;
            }
        });
        // null from service, ceiling equals lookup -> null
        assertNull(store.lookup(new CompositeName("a")));
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFound() throws Exception {
        store.lookup(new CompositeName("missing"));
    }

    @Test
    public void testParentReferenceResolveResult() throws Exception {
        bind("a", "parentObj");
        Object o = store.lookup(new CompositeName("a/b/c"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertEquals("parentObj", rr.getResolvedObj());
        assertEquals(new CompositeName("b/c"), rr.getRemainingName());
    }

    @Test
    public void testParentReferenceWithNns() throws Exception {
        Reference ref = new Reference("java.lang.String");
        ref.add(new StringRefAddr("nns", "x"));
        bind("a", ref);
        try {
            store.lookup(new CompositeName("a/b"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
        }
    }

    @Test
    public void testParentReferenceWithoutNns() throws Exception {
        Reference ref = new Reference("java.lang.String");
        bind("a", ref);
        Object o = store.lookup(new CompositeName("a/b"));
        assertTrue(o instanceof ResolveResult);
    }

    @Test
    public void testParentIsNamingContextAndChildContext() throws Exception {
        bind("a", new NamingContext(new CompositeName("a"), store, null));
        bind("a/b/c", "deep");
        Object o = store.lookup(new CompositeName("a/b"));
        assertTrue(o instanceof NamingContext);
    }

    @Test(expected = NameNotFoundException.class)
    public void testParentIsNamingContextNoChild() throws Exception {
        bind("a", new NamingContext(new CompositeName("a"), store, null));
        store.lookup(new CompositeName("a/x"));
    }

    @Test
    public void testIntermediateContext() throws Exception {
        bind("x/y", "v");
        Object o = store.lookup(new CompositeName("x"));
        assertTrue(o instanceof NamingContext);
    }

    @Test(expected = NameNotFoundException.class)
    public void testLowerNotParent() throws Exception {
        bind("a", "v");
        store.lookup(new CompositeName("b"));
    }

    @Test
    public void testIllegalState() throws Exception {
        bind("a", THROW_ISE);
        try {
            store.lookup(new CompositeName("a"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getCause() instanceof IllegalStateException);
        }
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        bind("a", THROW_SEC);
        store.lookup(new CompositeName("a"));
    }

    @Test
    public void testOtherThrowable() throws Exception {
        bind("a", THROW_RTE);
        try {
            store.lookup(new CompositeName("a"));
            fail();
        } catch (NamingException e) {
            assertFalse(e instanceof NameNotFoundException);
        }
    }
}
