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
    private static final ServiceName BASE = ServiceName.of("test", "base");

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
                        if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                        if (method.getName().equals("equals")) return proxy == args[0];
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
                            return values.containsKey(n) ? controller(values.get(n)) : null;
                        }
                        if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                        if (method.getName().equals("equals")) return proxy == args[0];
                        return null;
                    }
                });
        store = new ServiceBasedNamingStore(registry, BASE);
    }

    @Test
    public void testEmptyName() throws Exception {
        assertTrue(store.lookup(new CompositeName()) instanceof NamingContext);
    }

    @Test
    public void testPlainValue() throws Exception {
        values.put(BASE.append("a"), "hello");
        assertEquals("hello", store.lookup(new CompositeName("a")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        values.put(BASE.append("a"), new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return new ManagedReference() {
                    public void release() {}
                    public Object getInstance() { return "inst"; }
                };
            }
        });
        assertEquals("inst", store.lookup(new CompositeName("a")));
    }

    @Test
    public void testManagedReferenceFactoryNullRefBound() throws Exception {
        ServiceName sn = BASE.append("a");
        values.put(sn, new ManagedReferenceFactory() {
            public ManagedReference getReference() { return null; }
        });
        store.add(sn);
        assertNull(store.lookup(new CompositeName("a")));
    }

    @Test(expected = NameNotFoundException.class)
    public void testIllegalState() throws Exception {
        values.put(BASE.append("a"), new IllegalStateException("x"));
        store.lookup(new CompositeName("a"));
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        values.put(BASE.append("a"), new SecurityException("x"));
        store.lookup(new CompositeName("a"));
    }

    @Test
    public void testOtherException() throws Exception {
        values.put(BASE.append("a"), new RuntimeException("x"));
        try {
            store.lookup(new CompositeName("a"));
            fail();
        } catch (NameNotFoundException e) {
            fail();
        } catch (NamingException e) {
            // expected
        }
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFound() throws Exception {
        store.lookup(new CompositeName("missing"));
    }

    @Test
    public void testResolveResult() throws Exception {
        ServiceName parent = BASE.append("a");
        values.put(parent, "parentObj");
        store.add(parent);
        Object r = store.lookup(new CompositeName("a/b/c"));
        assertTrue(r instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) r;
        assertEquals("parentObj", rr.getResolvedObj());
        assertEquals(new CompositeName("b/c"), rr.getRemainingName());
    }

    @Test
    public void testReferenceWithoutNns() throws Exception {
        ServiceName parent = BASE.append("a");
        Reference ref = new Reference("java.lang.String");
        values.put(parent, ref);
        store.add(parent);
        Object r = store.lookup(new CompositeName("a/b"));
        assertTrue(r instanceof ResolveResult);
    }

    @Test(expected = CannotProceedException.class)
    public void testReferenceWithNns() throws Exception {
        ServiceName parent = BASE.append("a");
        Reference ref = new Reference("java.lang.String");
        ref.add(new StringRefAddr("nns", "x"));
        values.put(parent, ref);
        store.add(parent);
        store.lookup(new CompositeName("a/b"));
    }

    @Test
    public void testParentIsNamingContextThenChildContext() throws Exception {
        ServiceName parent = BASE.append("a");
        values.put(parent, new NamingContext(new CompositeName(), store, null));
        store.add(parent);
        store.add(BASE.append("a", "b", "c"));
        Object r = store.lookup(new CompositeName("a/b"));
        assertTrue(r instanceof NamingContext);
    }

    @Test(expected = NameNotFoundException.class)
    public void testParentIsNamingContextNotFound() throws Exception {
        ServiceName parent = BASE.append("a");
        values.put(parent, new NamingContext(new CompositeName(), store, null));
        store.add(parent);
        store.lookup(new CompositeName("a/b"));
    }

    @Test
    public void testLowerNotParent() throws Exception {
        store.add(BASE.append("a"));
        store.add(BASE.append("c", "d"));
        Object r = store.lookup(new CompositeName("c"));
        assertTrue(r instanceof NamingContext);
    }

    @Test(expected = NameNotFoundException.class)
    public void testCeilingNotChild() throws Exception {
        store.add(BASE.append("z"));
        store.lookup(new CompositeName("c"));
    }
}
