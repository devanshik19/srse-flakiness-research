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
    private static final ServiceName BASE = ServiceName.JBOSS;

    @Before
    public void setUp() {
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class[]{ServiceRegistry.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getService")) {
                            final ServiceName sn = (ServiceName) args[0];
                            if (!values.containsKey(sn) && !errors.containsKey(sn)) {
                                return null;
                            }
                            return controller(sn);
                        }
                        return null;
                    }
                });
        store = new ServiceBasedNamingStore(registry, BASE);
    }

    private ServiceController<?> controller(final ServiceName sn) {
        return (ServiceController<?>) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class[]{ServiceController.class}, new InvocationHandler() {
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getValue")) {
                            if (errors.containsKey(sn)) {
                                throw errors.get(sn);
                            }
                            return values.get(sn);
                        }
                        return null;
                    }
                });
    }

    @Test
    public void testEmptyName() throws Exception {
        assertTrue(store.lookup(new CompositeName()) instanceof NamingContext);
    }

    @Test
    public void testDirectValue() throws Exception {
        Object v = new Object();
        values.put(BASE.append("foo", "bar"), v);
        assertSame(v, store.lookup(new CompositeName("foo/bar")));
    }

    @Test
    public void testEmptyComponentSkipped() throws Exception {
        Object v = new Object();
        values.put(BASE.append("foo"), v);
        assertSame(v, store.lookup(new CompositeName("foo/")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        final Object inst = "instance";
        values.put(BASE.append("mrf"), new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return new ManagedReference() {
                    public void release() {
                    }
                    public Object getInstance() {
                        return inst;
                    }
                };
            }
        });
        assertEquals(inst, store.lookup(new CompositeName("mrf")));
    }

    @Test
    public void testManagedReferenceFactoryNullReference() throws Exception {
        ServiceName sn = BASE.append("mrf");
        values.put(sn, new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return null;
            }
        });
        store.add(sn);
        assertNull(store.lookup(new CompositeName("mrf")));
    }

    @Test
    public void testManagedReferenceFactoryNoDereference() throws Exception {
        ManagedReferenceFactory f = new ManagedReferenceFactory() {
            public ManagedReference getReference() {
                return null;
            }
        };
        values.put(BASE.append("mrf"), f);
        assertSame(f, store.lookup(new CompositeName("mrf"), false));
    }

    @Test(expected = NameNotFoundException.class)
    public void testIllegalState() throws Exception {
        errors.put(BASE.append("x"), new IllegalStateException("x"));
        store.lookup(new CompositeName("x"));
    }

    @Test(expected = SecurityException.class)
    public void testSecurityException() throws Exception {
        errors.put(BASE.append("x"), new SecurityException("x"));
        store.lookup(new CompositeName("x"));
    }

    @Test
    public void testOtherThrowable() throws Exception {
        errors.put(BASE.append("x"), new RuntimeException("x"));
        try {
            store.lookup(new CompositeName("x"));
            fail();
        } catch (NamingException e) {
            assertFalse(e instanceof NameNotFoundException);
        }
    }

    @Test(expected = NameNotFoundException.class)
    public void testNotFoundNothingBound() throws Exception {
        store.lookup(new CompositeName("missing"));
    }

    @Test
    public void testParentReferenceResolveResult() throws Exception {
        ServiceName parent = BASE.append("a");
        Object v = new Object();
        values.put(parent, v);
        store.add(parent);
        Object res = store.lookup(new CompositeName("a/b/c"));
        assertTrue(res instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) res;
        assertSame(v, rr.getResolvedObj());
        assertEquals(new CompositeName("b/c"), rr.getRemainingName());
    }

    @Test
    public void testParentReferenceWithoutNns() throws Exception {
        ServiceName parent = BASE.append("a");
        Reference ref = new Reference("java.lang.Object");
        values.put(parent, ref);
        store.add(parent);
        Object res = store.lookup(new CompositeName("a/b"));
        assertTrue(res instanceof ResolveResult);
    }

    @Test(expected = CannotProceedException.class)
    public void testParentReferenceWithNns() throws Exception {
        ServiceName parent = BASE.append("a");
        Reference ref = new Reference("java.lang.Object");
        ref.add(new StringRefAddr("nns", "x"));
        values.put(parent, ref);
        store.add(parent);
        store.lookup(new CompositeName("a/b"));
    }

    @Test(expected = NameNotFoundException.class)
    public void testParentIsNamingContext() throws Exception {
        ServiceName parent = BASE.append("a");
        values.put(parent, new NamingContext(new CompositeName(), store, null));
        store.add(parent);
        store.lookup(new CompositeName("a/b"));
    }

    @Test(expected = NameNotFoundException.class)
    public void testLowerNotParent() throws Exception {
        store.add(BASE.append("a"));
        store.lookup(new CompositeName("b"));
    }

    @Test
    public void testCeilingEqualsReturnsNull() throws Exception {
        store.add(BASE.append("a"));
        assertNull(store.lookup(new CompositeName("a")));
    }

    @Test
    public void testCeilingChildReturnsContext() throws Exception {
        store.add(BASE.append("a", "b"));
        Object res = store.lookup(new CompositeName("a"));
        assertTrue(res instanceof NamingContext);
    }

    @Test(expected = NameNotFoundException.class)
    public void testCeilingNotChild() throws Exception {
        store.add(BASE.append("z"));
        store.lookup(new CompositeName("a"));
    }
}
