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
    private final ServiceName base = ServiceName.of("testbase");

    private ServiceController<?> controller(final Object value) {
        return (ServiceController<?>) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceController.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getValue")) {
                            if (value instanceof Throwable) {
                                throw (Throwable) value;
                            }
                            return value;
                        }
                        if (method.getName().equals("hashCode")) {
                            return System.identityHashCode(proxy);
                        }
                        if (method.getName().equals("equals")) {
                            return proxy == args[0];
                        }
                        return null;
                    }
                });
    }

    @Before
    public void setUp() {
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceRegistry.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getService")) {
                            ServiceName n = (ServiceName) args[0];
                            if (values.containsKey(n)) {
                                return controller(values.get(n));
                            }
                            return null;
                        }
                        if (method.getName().equals("hashCode")) {
                            return System.identityHashCode(proxy);
                        }
                        if (method.getName().equals("equals")) {
                            return proxy == args[0];
                        }
                        return null;
                    }
                });
        store = new ServiceBasedNamingStore(registry, base);
    }

    private void bind(ServiceName name, Object value) {
        values.put(name, value);
        store.add(name);
    }

    @Test
    public void testEmptyName() throws Exception {
        Object o = store.lookup(new CompositeName());
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testPlainObject() throws Exception {
        Object v = new Object();
        bind(base.append("a", "b"), v);
        assertSame(v, store.lookup(new CompositeName("a/b")));
    }

    @Test
    public void testEmptyComponentsIgnored() throws Exception {
        Object v = new Object();
        bind(base.append("a"), v);
        assertSame(v, store.lookup(new CompositeName("a/")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        final Object v = new Object();
        bind(base.append("x"), new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return new ManagedReference() {
                    public void release() {
                    }

                    public Object getInstance() {
                        return v;
                    }
                };
            }
        });
        assertSame(v, store.lookup(new CompositeName("x")));
    }

    @Test
    public void testManagedReferenceFactoryNullReferenceBound() throws Exception {
        bind(base.append("x"), new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return null;
            }
        });
        assertNull(store.lookup(new CompositeName("x")));
    }

    @Test
    public void testNullValueBoundReturnsNull() throws Exception {
        bind(base.append("x"), null);
        assertNull(store.lookup(new CompositeName("x")));
    }

    @Test
    public void testNotFound() throws Exception {
        try {
            store.lookup(new CompositeName("missing"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getMessage().contains("missing"));
        }
    }

    @Test
    public void testNotFoundWithUnrelatedBindings() throws Exception {
        bind(base.append("a"), new Object());
        bind(base.append("z"), new Object());
        try {
            store.lookup(new CompositeName("m"));
            fail();
        } catch (NameNotFoundException expected) {
        }
    }

    @Test
    public void testIllegalStateException() throws Exception {
        values.put(base.append("bad"), new IllegalStateException("x"));
        try {
            store.lookup(new CompositeName("bad"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getCause() instanceof IllegalStateException);
        }
    }

    @Test
    public void testSecurityException() throws Exception {
        values.put(base.append("bad"), new SecurityException("x"));
        try {
            store.lookup(new CompositeName("bad"));
            fail();
        } catch (SecurityException expected) {
        }
    }

    @Test
    public void testOtherThrowable() throws Exception {
        values.put(base.append("bad"), new RuntimeException("x"));
        try {
            store.lookup(new CompositeName("bad"));
            fail();
        } catch (NameNotFoundException e) {
            fail();
        } catch (NamingException expected) {
        }
    }

    @Test
    public void testParentContext() throws Exception {
        store.add(base.append("foo", "bar"));
        Object o = store.lookup(new CompositeName("foo"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testParentIsObjectResolveResult() throws Exception {
        Object v = new Object();
        bind(base.append("p"), v);
        Object o = store.lookup(new CompositeName("p/c/d"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertSame(v, rr.getResolvedObj());
        assertEquals(new CompositeName("c/d"), rr.getRemainingName());
    }

    @Test
    public void testParentIsReferenceWithoutNns() throws Exception {
        Reference ref = new Reference("java.lang.Object");
        bind(base.append("p"), ref);
        Object o = store.lookup(new CompositeName("p/c"));
        assertTrue(o instanceof ResolveResult);
        assertSame(ref, ((ResolveResult) o).getResolvedObj());
    }

    @Test
    public void testParentIsReferenceWithNns() throws Exception {
        Reference ref = new Reference("java.lang.Object");
        ref.add(new StringRefAddr("nns", "value"));
        bind(base.append("p"), ref);
        try {
            store.lookup(new CompositeName("p/c"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
            assertEquals(new CompositeName("p/c"), e.getRemainingName());
        }
    }

    @Test
    public void testParentIsNamingContextNotFound() throws Exception {
        bind(base.append("p"), new NamingContext(new CompositeName("p"), store, null));
        try {
            store.lookup(new CompositeName("p/c"));
            fail();
        } catch (NameNotFoundException expected) {
        }
    }

    @Test
    public void testParentIsNamingContextWithChild() throws Exception {
        bind(base.append("p"), new NamingContext(new CompositeName("p"), store, null));
        store.add(base.append("p", "c", "d"));
        Object o = store.lookup(new CompositeName("p/c"));
        assertTrue(o instanceof NamingContext);
    }
}
