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
    private final Map<ServiceName, Throwable> errors = new HashMap<ServiceName, Throwable>();
    private ServiceBasedNamingStore store;
    private static final ServiceName BASE = ServiceName.of("test", "base");

    @Before
    public void setUp() {
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceRegistry.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getService")) {
                            final ServiceName sn = (ServiceName) args[0];
                            if (!values.containsKey(sn) && !errors.containsKey(sn)) {
                                return null;
                            }
                            return Proxy.newProxyInstance(getClass().getClassLoader(),
                                    new Class<?>[]{ServiceController.class}, new InvocationHandler() {
                                        public Object invoke(Object p, Method m, Object[] a) throws Throwable {
                                            if (m.getName().equals("getValue")) {
                                                if (errors.containsKey(sn)) {
                                                    throw errors.get(sn);
                                                }
                                                return values.get(sn);
                                            }
                                            return null;
                                        }
                                    });
                        }
                        return null;
                    }
                });
        store = new ServiceBasedNamingStore(registry, BASE);
    }

    private static ManagedReferenceFactory factory(final Object instance, final boolean nullRef) {
        return new ManagedReferenceFactory() {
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
        values.put(BASE.append("a"), "value");
        assertEquals("value", store.lookup(new CompositeName("a")));
    }

    @Test
    public void testEmptyPartsSkipped() throws Exception {
        values.put(BASE.append("a").append("b"), "value");
        assertEquals("value", store.lookup(new CompositeName("a//b")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        values.put(BASE.append("a"), factory("inst", false));
        assertEquals("inst", store.lookup(new CompositeName("a")));
    }

    @Test
    public void testManagedReferenceFactoryNullReference() throws Exception {
        ServiceName sn = BASE.append("a");
        values.put(sn, factory("inst", true));
        store.add(sn);
        assertNull(store.lookup(new CompositeName("a")));
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFound() throws Exception {
        store.lookup(new CompositeName("missing"));
    }

    @Test
    public void testNullBoundValue() throws Exception {
        ServiceName sn = BASE.append("a");
        store.add(sn);
        assertNull(store.lookup(new CompositeName("a")));
    }

    @Test
    public void testImplicitContext() throws Exception {
        ServiceName sn = BASE.append("a").append("b");
        values.put(sn, "x");
        store.add(sn);
        Object o = store.lookup(new CompositeName("a"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testParentResolveResult() throws Exception {
        ServiceName parent = BASE.append("a");
        values.put(parent, "linkObj");
        store.add(parent);
        Object o = store.lookup(new CompositeName("a/b/c"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertEquals("linkObj", rr.getResolvedObj());
        assertEquals(new CompositeName("b/c"), rr.getRemainingName());
    }

    @Test
    public void testParentReferenceWithoutNns() throws Exception {
        ServiceName parent = BASE.append("a");
        Reference ref = new Reference("java.lang.String");
        values.put(parent, ref);
        store.add(parent);
        Object o = store.lookup(new CompositeName("a/b"));
        assertTrue(o instanceof ResolveResult);
        assertSame(ref, ((ResolveResult) o).getResolvedObj());
    }

    @Test
    public void testParentReferenceWithNns() throws Exception {
        ServiceName parent = BASE.append("a");
        Reference ref = new Reference("java.lang.String", new StringRefAddr("nns", "x"));
        values.put(parent, ref);
        store.add(parent);
        try {
            store.lookup(new CompositeName("a/b"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
        }
    }

    @Test(expected = NameNotFoundException.class)
    public void testParentIsNamingContext() throws Exception {
        ServiceName parent = BASE.append("a");
        values.put(parent, new NamingContext(new CompositeName("a"), store, null));
        store.add(parent);
        store.lookup(new CompositeName("a/b"));
    }

    @Test(expected = NameNotFoundException.class)
    public void testLowerNotParent() throws Exception {
        store.add(BASE.append("a"));
        store.lookup(new CompositeName("b"));
    }

    @Test(expected = NameNotFoundException.class)
    public void testCeilingNotChild() throws Exception {
        store.add(BASE.append("z"));
        store.lookup(new CompositeName("b"));
    }

    @Test
    public void testIllegalStateException() throws Exception {
        errors.put(BASE.append("a"), new IllegalStateException("bad"));
        try {
            store.lookup(new CompositeName("a"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getCause() instanceof IllegalStateException);
        }
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        errors.put(BASE.append("a"), new SecurityException("sec"));
        store.lookup(new CompositeName("a"));
    }

    @Test
    public void testOtherThrowable() throws Exception {
        errors.put(BASE.append("a"), new RuntimeException("boom"));
        try {
            store.lookup(new CompositeName("a"));
            fail();
        } catch (NamingException e) {
            assertNotNull(e);
        }
    }
}
