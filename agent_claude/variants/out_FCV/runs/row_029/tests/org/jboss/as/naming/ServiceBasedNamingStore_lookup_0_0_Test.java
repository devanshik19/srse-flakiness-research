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

    @Before
    public void setUp() {
        values.clear();
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceRegistry.class}, new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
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
        store = new ServiceBasedNamingStore(registry, BASE);
    }

    private ServiceController<?> controller(final Object value) {
        return (ServiceController<?>) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceController.class}, new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getValue")) {
                            if (value instanceof RuntimeException) {
                                throw (RuntimeException) value;
                            }
                            if (value instanceof Error) {
                                throw (Error) value;
                            }
                            return value;
                        }
                        return null;
                    }
                });
    }

    private static ManagedReferenceFactory factory(final Object instance, final boolean nullRef) {
        return new ManagedReferenceFactory() {
            @Override
            public ManagedReference getReference() {
                if (nullRef) {
                    return null;
                }
                return new ManagedReference() {
                    public void release() {
                    }

                    public Object getInstance() {
                        return instance;
                    }
                };
            }
        };
    }

    @Test
    public void testEmptyName() throws Exception {
        Object o = store.lookup(new CompositeName());
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testDirectValue() throws Exception {
        Object v = new Object();
        values.put(BASE.append("a", "b"), v);
        assertSame(v, store.lookup(new CompositeName("a/b")));
    }

    @Test
    public void testEmptyComponentsIgnored() throws Exception {
        Object v = new Object();
        values.put(BASE.append("a"), v);
        assertSame(v, store.lookup(new CompositeName("a/")));
    }

    @Test
    public void testManagedReferenceFactoryDereferenced() throws Exception {
        values.put(BASE.append("x"), factory("hello", false));
        assertEquals("hello", store.lookup(new CompositeName("x")));
    }

    @Test
    public void testManagedReferenceNullBoundReturnsNull() throws Exception {
        ServiceName sn = BASE.append("x");
        values.put(sn, factory("hello", true));
        store.add(sn);
        assertNull(store.lookup(new CompositeName("x")));
    }

    @Test(expected = NameNotFoundException.class)
    public void testManagedReferenceNullNotBound() throws Exception {
        values.put(BASE.append("x"), factory("hello", true));
        store.lookup(new CompositeName("x"));
    }

    @Test
    public void testNotFound() throws Exception {
        try {
            store.lookup(new CompositeName("nothing"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getMessage().contains("nothing"));
        }
    }

    @Test
    public void testIllegalState() throws Exception {
        IllegalStateException ise = new IllegalStateException("x");
        values.put(BASE.append("ise"), ise);
        try {
            store.lookup(new CompositeName("ise"));
            fail();
        } catch (NameNotFoundException e) {
            assertSame(ise, e.getCause());
        }
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        values.put(BASE.append("sec"), new SecurityException("x"));
        store.lookup(new CompositeName("sec"));
    }

    @Test
    public void testOtherThrowable() throws Exception {
        values.put(BASE.append("err"), new UnsupportedOperationException("x"));
        try {
            store.lookup(new CompositeName("err"));
            fail();
        } catch (NamingException e) {
            assertFalse(e instanceof NameNotFoundException);
        }
    }

    @Test
    public void testParentContextFromCeiling() throws Exception {
        store.add(BASE.append("foo", "bar"));
        Object o = store.lookup(new CompositeName("foo"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testLowerParentResolveResult() throws Exception {
        ServiceName parent = BASE.append("link");
        Object v = "linked";
        values.put(parent, v);
        store.add(parent);
        Object o = store.lookup(new CompositeName("link/sub/x"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertEquals("linked", rr.getResolvedObj());
        assertEquals(new CompositeName("sub/x"), rr.getRemainingName());
    }

    @Test
    public void testLowerParentReferenceWithoutNns() throws Exception {
        ServiceName parent = BASE.append("ref");
        Reference ref = new Reference("java.lang.String");
        values.put(parent, ref);
        store.add(parent);
        Object o = store.lookup(new CompositeName("ref/a"));
        assertTrue(o instanceof ResolveResult);
        assertSame(ref, ((ResolveResult) o).getResolvedObj());
    }

    @Test
    public void testLowerParentReferenceWithNns() throws Exception {
        ServiceName parent = BASE.append("ref");
        Reference ref = new Reference("java.lang.String", new StringRefAddr("nns", "v"));
        values.put(parent, ref);
        store.add(parent);
        try {
            store.lookup(new CompositeName("ref/a"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
            assertEquals(new CompositeName("ref/a"), e.getRemainingName());
        }
    }

    @Test
    public void testLowerParentIsNamingContextNotFound() throws Exception {
        ServiceName parent = BASE.append("ctx");
        values.put(parent, new NamingContext(new CompositeName(), store, null));
        store.add(parent);
        try {
            store.lookup(new CompositeName("ctx/a"));
            fail();
        } catch (NameNotFoundException expected) {
        }
    }

    @Test
    public void testLowerParentIsNamingContextWithChild() throws Exception {
        ServiceName parent = BASE.append("ctx");
        values.put(parent, new NamingContext(new CompositeName(), store, null));
        store.add(parent);
        store.add(BASE.append("ctx", "a", "b"));
        Object o = store.lookup(new CompositeName("ctx/a"));
        assertTrue(o instanceof NamingContext);
    }

    @Test(expected = NameNotFoundException.class)
    public void testLowerNotParent() throws Exception {
        store.add(BASE.append("aaa"));
        store.add(BASE.append("zzz"));
        store.lookup(new CompositeName("mmm"));
    }
}
