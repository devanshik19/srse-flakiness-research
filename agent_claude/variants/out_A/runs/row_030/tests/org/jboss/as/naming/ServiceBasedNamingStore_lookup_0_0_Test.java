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
    private final Map<ServiceName, Throwable> errors = new HashMap<ServiceName, Throwable>();
    private ServiceBasedNamingStore store;
    private final ServiceName base = ServiceName.of("base");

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
                            return controller(sn);
                        }
                        if (method.getName().equals("hashCode")) return 1;
                        if (method.getName().equals("equals")) return proxy == args[0];
                        if (method.getName().equals("toString")) return "registry";
                        return null;
                    }
                });
        store = new ServiceBasedNamingStore(registry, base);
    }

    private ServiceController<?> controller(final ServiceName sn) {
        return (ServiceController<?>) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceController.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getValue")) {
                            if (errors.containsKey(sn)) throw errors.get(sn);
                            return values.get(sn);
                        }
                        if (method.getName().equals("hashCode")) return 1;
                        if (method.getName().equals("equals")) return proxy == args[0];
                        if (method.getName().equals("toString")) return "controller";
                        return null;
                    }
                });
    }

    @Test
    public void testEmptyName() throws Exception {
        Object o = store.lookup(new CompositeName());
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testDirectValue() throws Exception {
        values.put(base.append("a"), "hello");
        assertEquals("hello", store.lookup(new CompositeName("a")));
    }

    @Test
    public void testEmptyPartsIgnored() throws Exception {
        values.put(base.append("a").append("b"), "v");
        assertEquals("v", store.lookup(new CompositeName("a//b")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        values.put(base.append("mrf"), new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return new ManagedReference() {
                    public void release() {
                    }

                    public Object getInstance() {
                        return "instance";
                    }
                };
            }
        });
        assertEquals("instance", store.lookup(new CompositeName("mrf")));
    }

    @Test
    public void testManagedReferenceFactoryNullReference() throws Exception {
        ServiceName sn = base.append("mrf");
        values.put(sn, new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return null;
            }
        });
        store.add(sn);
        // returns null -> ceiling equals lookupName -> null
        assertNull(store.lookup(new CompositeName("mrf")));
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFound() throws Exception {
        store.lookup(new CompositeName("missing"));
    }

    @Test
    public void testNotFoundUnrelatedBound() throws Exception {
        store.add(base.append("zzz"));
        store.add(base.append("aaa"));
        try {
            store.lookup(new CompositeName("mmm"));
            fail();
        } catch (NameNotFoundException e) {
            // expected
        }
    }

    @Test
    public void testImplicitContext() throws Exception {
        store.add(base.append("ctx").append("child"));
        Object o = store.lookup(new CompositeName("ctx"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testResolveResultFromParent() throws Exception {
        ServiceName parent = base.append("link");
        values.put(parent, "linkValue");
        store.add(parent);
        Object o = store.lookup(new CompositeName("link/x/y"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertEquals("linkValue", rr.getResolvedObj());
        assertEquals(new CompositeName("x/y"), rr.getRemainingName());
    }

    @Test
    public void testParentReferenceWithoutNns() throws Exception {
        ServiceName parent = base.append("ref");
        Reference ref = new Reference("java.lang.String");
        values.put(parent, ref);
        store.add(parent);
        Object o = store.lookup(new CompositeName("ref/x"));
        assertTrue(o instanceof ResolveResult);
        assertSame(ref, ((ResolveResult) o).getResolvedObj());
    }

    @Test
    public void testParentReferenceWithNns() throws Exception {
        ServiceName parent = base.append("ref");
        Reference ref = new Reference("java.lang.String", new StringRefAddr("nns", "val"));
        values.put(parent, ref);
        store.add(parent);
        Name name = new CompositeName("ref/x");
        try {
            store.lookup(name);
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
            assertEquals(name, e.getRemainingName());
        }
    }

    @Test
    public void testParentIsNamingContext() throws Exception {
        ServiceName parent = base.append("ctx");
        values.put(parent, new NamingContext(new CompositeName("ctx"), store, null));
        store.add(parent);
        try {
            store.lookup(new CompositeName("ctx/x"));
            fail();
        } catch (NameNotFoundException e) {
            // expected
        }
    }

    @Test
    public void testParentIsNamingContextWithChild() throws Exception {
        ServiceName parent = base.append("ctx");
        values.put(parent, new NamingContext(new CompositeName("ctx"), store, null));
        store.add(parent);
        store.add(parent.append("x").append("y"));
        Object o = store.lookup(new CompositeName("ctx/x"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testIllegalStateException() throws Exception {
        errors.put(base.append("bad"), new IllegalStateException("boom"));
        try {
            store.lookup(new CompositeName("bad"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getCause() instanceof IllegalStateException);
        }
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        errors.put(base.append("sec"), new SecurityException("no"));
        store.lookup(new CompositeName("sec"));
    }

    @Test(expected = NamingException.class)
    public void testOtherException() throws Exception {
        errors.put(base.append("err"), new RuntimeException("err"));
        store.lookup(new CompositeName("err"));
    }
}
