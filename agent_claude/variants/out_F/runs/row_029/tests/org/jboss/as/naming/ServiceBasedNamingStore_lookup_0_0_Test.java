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
    private RuntimeException toThrow;
    private ServiceBasedNamingStore store;
    private static final ServiceName BASE = ServiceName.of("test", "base");

    @Before
    public void setUp() {
        values.clear();
        toThrow = null;
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceRegistry.class}, new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if ("getService".equals(method.getName())) {
                            if (toThrow != null) {
                                throw toThrow;
                            }
                            ServiceName sn = (ServiceName) args[0];
                            if (!values.containsKey(sn)) {
                                return null;
                            }
                            return controller(values.get(sn));
                        }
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
                        if ("getValue".equals(method.getName())) {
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
                    @Override
                    public void release() {
                    }

                    @Override
                    public Object getInstance() {
                        return instance;
                    }
                };
            }
        };
    }

    @Test
    public void testEmptyName() throws Exception {
        Object obj = store.lookup(new CompositeName());
        assertTrue(obj instanceof NamingContext);
    }

    @Test
    public void testPlainObject() throws Exception {
        Object v = new Object();
        values.put(BASE.append("foo"), v);
        assertSame(v, store.lookup(new CompositeName("foo")));
    }

    @Test
    public void testEmptyComponentsSkipped() throws Exception {
        Object v = new Object();
        values.put(BASE.append("foo", "bar"), v);
        assertSame(v, store.lookup(new CompositeName("foo//bar")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        values.put(BASE.append("foo"), factory("hello", false));
        assertEquals("hello", store.lookup(new CompositeName("foo")));
    }

    @Test
    public void testManagedReferenceFactoryNullReferenceBound() throws Exception {
        ServiceName sn = BASE.append("foo");
        values.put(sn, factory(null, true));
        store.add(sn);
        assertNull(store.lookup(new CompositeName("foo")));
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFound() throws Exception {
        store.lookup(new CompositeName("missing"));
    }

    @Test
    public void testIllegalState() throws Exception {
        toThrow = new IllegalStateException("x");
        try {
            store.lookup(new CompositeName("foo"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getCause() instanceof IllegalStateException);
        }
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        toThrow = new SecurityException("x");
        store.lookup(new CompositeName("foo"));
    }

    @Test
    public void testOtherException() throws Exception {
        toThrow = new RuntimeException("x");
        try {
            store.lookup(new CompositeName("foo"));
            fail();
        } catch (NameNotFoundException e) {
            fail();
        } catch (NamingException e) {
            // expected
        }
    }

    @Test
    public void testParentContextFromCeiling() throws Exception {
        store.add(BASE.append("foo", "bar"));
        Object obj = store.lookup(new CompositeName("foo"));
        assertTrue(obj instanceof NamingContext);
    }

    @Test
    public void testResolveResultFromLowerParent() throws Exception {
        ServiceName parent = BASE.append("foo");
        Object v = new Object();
        values.put(parent, v);
        store.add(parent);
        Object obj = store.lookup(new CompositeName("foo/bar/baz"));
        assertTrue(obj instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) obj;
        assertSame(v, rr.getResolvedObj());
        assertEquals("bar/baz", rr.getRemainingName().toString());
    }

    @Test
    public void testResolveResultReferenceWithoutNns() throws Exception {
        ServiceName parent = BASE.append("foo");
        Reference ref = new Reference("java.lang.String");
        values.put(parent, ref);
        store.add(parent);
        Object obj = store.lookup(new CompositeName("foo/bar"));
        assertTrue(obj instanceof ResolveResult);
    }

    @Test
    public void testReferenceWithNns() throws Exception {
        ServiceName parent = BASE.append("foo");
        Reference ref = new Reference("java.lang.String", new StringRefAddr("nns", "x"));
        values.put(parent, ref);
        store.add(parent);
        try {
            store.lookup(new CompositeName("foo/bar"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
        }
    }

    @Test(expected = NameNotFoundException.class)
    public void testLowerIsNamingContext() throws Exception {
        ServiceName parent = BASE.append("foo");
        values.put(parent, new NamingContext(new CompositeName(), store, null));
        store.add(parent);
        store.lookup(new CompositeName("foo/bar"));
    }

    @Test
    public void testLowerIsNamingContextWithCeilingChild() throws Exception {
        ServiceName parent = BASE.append("foo");
        values.put(parent, new NamingContext(new CompositeName(), store, null));
        store.add(parent);
        store.add(BASE.append("foo", "bar", "baz"));
        Object obj = store.lookup(new CompositeName("foo/bar"));
        assertTrue(obj instanceof NamingContext);
    }

    @Test(expected = NameNotFoundException.class)
    public void testLowerNotParentCeilingNotChild() throws Exception {
        store.add(BASE.append("aaa"));
        store.add(BASE.append("zzz"));
        store.lookup(new CompositeName("mmm"));
    }

    @Test
    public void testDelegatesWithDereferenceTrue() throws Exception {
        values.put(BASE.append("foo"), factory("x", false));
        assertEquals(store.lookup(new CompositeName("foo"), true), store.lookup(new CompositeName("foo")));
        assertTrue(store.lookup(new CompositeName("foo"), false) instanceof ManagedReferenceFactory);
    }
}
