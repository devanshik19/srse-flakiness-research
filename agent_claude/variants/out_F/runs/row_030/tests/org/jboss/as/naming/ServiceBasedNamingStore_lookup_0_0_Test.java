package org.jboss.as.naming;

import static org.junit.Assert.*;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import javax.naming.CannotProceedException;
import javax.naming.CompositeName;
import javax.naming.Name;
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
                            final ServiceName sn = (ServiceName) args[0];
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
        store = new ServiceBasedNamingStore(registry, ServiceName.JBOSS);
    }

    private static ServiceController<?> controller(final Object value) {
        return (ServiceController<?>) Proxy.newProxyInstance(ServiceBasedNamingStore_lookup_0_0_Test.class.getClassLoader(),
                new Class<?>[]{ServiceController.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if (method.getName().equals("getValue")) {
                            if (value == THROW_ISE) throw new IllegalStateException("x");
                            if (value == THROW_RTE) throw new RuntimeException("y");
                            if (value == THROW_SEC) throw new SecurityException("z");
                            return value;
                        }
                        if (method.getName().equals("hashCode")) return 1;
                        if (method.getName().equals("equals")) return proxy == args[0];
                        return null;
                    }
                });
    }

    private void bind(String name, Object value) {
        ServiceName sn = ServiceName.JBOSS.append(name.split("/"));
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
        bind("foo", "bar");
        assertEquals("bar", store.lookup(new CompositeName("foo")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        bind("mrf", new ManagedReferenceFactory() {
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
        assertEquals("inst", store.lookup(new CompositeName("mrf")));
    }

    @Test
    public void testManagedReferenceFactoryNullReference() throws Exception {
        bind("mrf/x", new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return null;
            }
        });
        // null value, bound exactly -> returns null
        assertNull(store.lookup(new CompositeName("mrf/x")));
    }

    @Test
    public void testDereferenceFalse() throws Exception {
        ManagedReferenceFactory f = new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return null;
            }
        };
        bind("f", f);
        assertSame(f, store.lookup(new CompositeName("f"), false));
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFound() throws Exception {
        store.lookup(new CompositeName("missing"));
    }

    @Test
    public void testParentReferenceResolveResult() throws Exception {
        Reference ref = new Reference("java.lang.String");
        bind("ref", ref);
        Object o = store.lookup(new CompositeName("ref/a/b"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertSame(ref, rr.getResolvedObj());
        assertEquals(new CompositeName("a/b"), rr.getRemainingName());
    }

    @Test
    public void testParentNonReferenceResolveResult() throws Exception {
        bind("str", "value");
        Object o = store.lookup(new CompositeName("str/a"));
        assertTrue(o instanceof ResolveResult);
        assertEquals("value", ((ResolveResult) o).getResolvedObj());
    }

    @Test
    public void testParentReferenceWithNns() throws Exception {
        Reference ref = new Reference("java.lang.String");
        ref.add(new StringRefAddr("nns", "x"));
        bind("nref", ref);
        try {
            store.lookup(new CompositeName("nref/a"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
        }
    }

    @Test
    public void testParentNamingContextThenChildContext() throws Exception {
        NamingContext ctx = new NamingContext(new CompositeName(), store, null);
        bind("ctx", ctx);
        bind("ctx/a/b", "deep");
        Object o = store.lookup(new CompositeName("ctx/a"));
        assertTrue(o instanceof NamingContext);
    }

    @Test(expected = NameNotFoundException.class)
    public void testParentNamingContextNoChild() throws Exception {
        NamingContext ctx = new NamingContext(new CompositeName(), store, null);
        bind("ctx2", ctx);
        store.lookup(new CompositeName("ctx2/zz"));
    }

    @Test
    public void testIntermediateContext() throws Exception {
        bind("a/b/c", "v");
        Object o = store.lookup(new CompositeName("a/b"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testLowerNotParent() throws Exception {
        bind("a", "x");
        try {
            store.lookup(new CompositeName("b"));
            fail();
        } catch (NameNotFoundException e) {
            // expected
        }
    }

    @Test
    public void testBoundButNullValue() throws Exception {
        bind("nullval", null);
        assertNull(store.lookup(new CompositeName("nullval")));
    }

    @Test(expected = NameNotFoundException.class)
    public void testIllegalStateException() throws Exception {
        bind("ise", THROW_ISE);
        store.lookup(new CompositeName("ise"));
    }

    @Test(expected = NamingException.class)
    public void testOtherThrowable() throws Exception {
        bind("rte", THROW_RTE);
        store.lookup(new CompositeName("rte"));
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        bind("sec", THROW_SEC);
        store.lookup(new CompositeName("sec"));
    }

    @Test
    public void testEmptyComponentsIgnored() throws Exception {
        bind("e", "val");
        Name n = new CompositeName("e/");
        assertEquals("val", store.lookup(n));
    }
}
