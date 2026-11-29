package org.jboss.as.naming;

import static org.junit.Assert.*;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import javax.naming.CannotProceedException;
import javax.naming.CompositeName;
import javax.naming.Context;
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

    private static final ServiceName BASE = ServiceName.of("test", "base");
    private final Map<ServiceName, Object> values = new HashMap<ServiceName, Object>();
    private final Map<ServiceName, Throwable> errors = new HashMap<ServiceName, Throwable>();
    private ServiceBasedNamingStore store;

    @Before
    public void setUp() {
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceRegistry.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getService")) {
                            final ServiceName sn = (ServiceName) args[0];
                            if (errors.containsKey(sn)) {
                                throw errors.get(sn);
                            }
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
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if (method.getName().equals("getValue")) {
                            return value;
                        }
                        return null;
                    }
                });
    }

    private void bind(String path, Object value) {
        ServiceName sn = BASE.append(path.split("/"));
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
        bind("a/b", "hello");
        assertEquals("hello", store.lookup(new CompositeName("a/b")));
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
        bind("mrf", new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return null;
            }
        });
        // returns null from binder -> ceiling equals lookupName -> null
        assertNull(store.lookup(new CompositeName("mrf")));
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFound() throws Exception {
        store.lookup(new CompositeName("nothing"));
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFoundWithUnrelatedLowerAndCeiling() throws Exception {
        bind("a", "x");
        bind("z", "y");
        store.lookup(new CompositeName("m"));
    }

    @Test
    public void testParentContext() throws Exception {
        bind("a/b", "x");
        Object o = store.lookup(new CompositeName("a"));
        assertTrue(o instanceof Context);
    }

    @Test
    public void testParentResolveResult() throws Exception {
        bind("a", "parentVal");
        Object o = store.lookup(new CompositeName("a/b/c"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertEquals("parentVal", rr.getResolvedObj());
        assertEquals(new CompositeName("b/c"), rr.getRemainingName());
    }

    @Test
    public void testParentReferenceWithoutNns() throws Exception {
        Reference ref = new Reference("java.lang.Object");
        bind("a", ref);
        Object o = store.lookup(new CompositeName("a/b"));
        assertTrue(o instanceof ResolveResult);
    }

    @Test
    public void testParentReferenceWithNns() throws Exception {
        Reference ref = new Reference("java.lang.Object");
        ref.add(new StringRefAddr("nns", "x"));
        bind("a", ref);
        try {
            store.lookup(new CompositeName("a/b"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
        }
    }

    @Test(expected = NameNotFoundException.class)
    public void testParentIsNamingContext() throws Exception {
        bind("a", new NamingContext(new CompositeName("a"), store, null));
        store.lookup(new CompositeName("a/b"));
    }

    @Test
    public void testIllegalStateException() throws Exception {
        errors.put(BASE.append("bad"), new IllegalStateException("boom"));
        try {
            store.lookup(new CompositeName("bad"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getCause() instanceof IllegalStateException);
        }
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        errors.put(BASE.append("sec"), new SecurityException("boom"));
        store.lookup(new CompositeName("sec"));
    }

    @Test
    public void testOtherThrowable() throws Exception {
        errors.put(BASE.append("err"), new RuntimeException("boom"));
        try {
            store.lookup(new CompositeName("err"));
            fail();
        } catch (NamingException e) {
            assertFalse(e instanceof NameNotFoundException);
        }
    }

    @Test
    public void testEmptyComponentsSkipped() throws Exception {
        bind("a", "v");
        assertEquals("v", store.lookup(new CompositeName("a/")));
    }
}
