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

    private static final ServiceName BASE = ServiceName.of("test", "base");
    private Map<ServiceName, Object> values;
    private Map<ServiceName, RuntimeException> errors;
    private ServiceBasedNamingStore store;

    @Before
    public void setUp() {
        values = new HashMap<>();
        errors = new HashMap<>();
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceRegistry.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) {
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
                            if (value instanceof Error) {
                                throw (Error) value;
                            }
                            return value;
                        }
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
        bind("foo", "bar");
        assertEquals("bar", store.lookup(new CompositeName("foo")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        bind("mrf", new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return new ManagedReference() {
                    public void release() {}
                    public Object getInstance() { return "inst"; }
                };
            }
        });
        assertEquals("inst", store.lookup(new CompositeName("mrf")));
    }

    @Test
    public void testManagedReferenceFactoryNullRef() throws Exception {
        bind("mrfnull", new ManagedReferenceFactory() {
            public ManagedReference getReference() { return null; }
        });
        // returns null, then ceiling equals -> null
        assertNull(store.lookup(new CompositeName("mrfnull")));
    }

    @Test
    public void testParentIsReference() throws Exception {
        Reference ref = new Reference("java.lang.String");
        bind("ref", ref);
        Object o = store.lookup(new CompositeName("ref/child/x"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertSame(ref, rr.getResolvedObj());
        assertEquals(new CompositeName("child/x"), rr.getRemainingName());
    }

    @Test
    public void testParentIsNnsReference() throws Exception {
        Reference ref = new Reference("java.lang.String");
        ref.add(new StringRefAddr("nns", "x"));
        bind("nnsref", ref);
        try {
            store.lookup(new CompositeName("nnsref/child"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
        }
    }

    @Test
    public void testParentIsNamingContext() throws Exception {
        NamingContext ctx = new NamingContext(new CompositeName(), store, null);
        bind("ctx", ctx);
        bind("ctx/sub/leaf", "v");
        Object o = store.lookup(new CompositeName("ctx/sub"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testParentIsNamingContextNotFound() throws Exception {
        NamingContext ctx = new NamingContext(new CompositeName(), store, null);
        bind("ctx", ctx);
        try {
            store.lookup(new CompositeName("ctx/missing"));
            fail();
        } catch (NameNotFoundException expected) {
        }
    }

    @Test
    public void testImplicitContext() throws Exception {
        bind("a/b/c", "v");
        Object o = store.lookup(new CompositeName("a/b"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testLowerNotParent() throws Exception {
        bind("aaa", "v");
        try {
            store.lookup(new CompositeName("zzz"));
            fail();
        } catch (NameNotFoundException expected) {
        }
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFoundEmptyStore() throws Exception {
        store.lookup(new CompositeName("nothing"));
    }

    @Test
    public void testBoundNullValue() throws Exception {
        bind("nullval", null);
        assertNull(store.lookup(new CompositeName("nullval")));
    }

    @Test
    public void testIllegalStateException() throws Exception {
        errors.put(BASE.append("ise"), new IllegalStateException("x"));
        try {
            store.lookup(new CompositeName("ise"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getCause() instanceof IllegalStateException);
        }
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        errors.put(BASE.append("sec"), new SecurityException("x"));
        store.lookup(new CompositeName("sec"));
    }

    @Test
    public void testOtherThrowable() throws Exception {
        errors.put(BASE.append("rte"), new RuntimeException("x"));
        try {
            store.lookup(new CompositeName("rte"));
            fail();
        } catch (NamingException e) {
            assertFalse(e instanceof NameNotFoundException);
        }
    }

    @Test
    public void testEmptyComponentsIgnored() throws Exception {
        bind("foo", "bar");
        CompositeName n = new CompositeName();
        n.add("foo");
        n.add("");
        assertEquals("bar", store.lookup(n));
    }
}
