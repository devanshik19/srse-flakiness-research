package org.jboss.as.naming;

import static org.junit.Assert.*;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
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

    private static final Object NULL_VALUE = new Object();

    private final Map<ServiceName, Object> services = new HashMap<ServiceName, Object>();
    private ServiceBasedNamingStore store;
    private ServiceName base;

    @Before
    public void setUp() {
        services.clear();
        base = ServiceName.of("sbnstest", "base");
        ServiceRegistry registry = (ServiceRegistry) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceRegistry.class}, new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getService")) {
                            final Object v = services.get(args[0]);
                            if (v == null) {
                                return null;
                            }
                            return controller(v);
                        }
                        if (method.getName().equals("hashCode")) {
                            return System.identityHashCode(proxy);
                        }
                        if (method.getName().equals("equals")) {
                            return proxy == args[0];
                        }
                        if (method.getName().equals("toString")) {
                            return "registry";
                        }
                        return null;
                    }
                });
        store = new ServiceBasedNamingStore(registry, base);
    }

    private ServiceController<?> controller(final Object value) {
        return (ServiceController<?>) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ServiceController.class}, new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if (method.getName().equals("getValue")) {
                            if (value instanceof Throwable) {
                                throw (Throwable) value;
                            }
                            return value == NULL_VALUE ? null : value;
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

    private void bind(ServiceName name, Object value) {
        services.put(name, value);
        store.add(name);
    }

    @Test
    public void testEmptyName() throws Exception {
        Object o = store.lookup(new CompositeName());
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testDirectValue() throws Exception {
        Object v = "value";
        bind(base.append("a"), v);
        assertSame(v, store.lookup(new CompositeName("a")));
    }

    @Test
    public void testManagedReferenceFactory() throws Exception {
        final Object inst = new Object();
        bind(base.append("mrf"), new ManagedReferenceFactory() {
            @Override
            public ManagedReference getReference() {
                return new ManagedReference() {
                    @Override
                    public void release() {
                    }

                    @Override
                    public Object getInstance() {
                        return inst;
                    }
                };
            }
        });
        assertSame(inst, store.lookup(new CompositeName("mrf")));
    }

    @Test
    public void testManagedReferenceFactoryNullReference() throws Exception {
        bind(base.append("mrfnull"), new ManagedReferenceFactory() {
            @Override
            public ManagedReference getReference() {
                return null;
            }
        });
        // value null and bound -> ceiling equals -> null
        assertNull(store.lookup(new CompositeName("mrfnull")));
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
    public void testParentContextFromBoundChild() throws Exception {
        store.add(base.append("ctx", "child"));
        Object o = store.lookup(new CompositeName("ctx"));
        assertTrue(o instanceof NamingContext);
    }

    @Test
    public void testResolveResultFromParentValue() throws Exception {
        Object parent = "parentValue";
        bind(base.append("p"), parent);
        Object o = store.lookup(new CompositeName("p/x/y"));
        assertTrue(o instanceof ResolveResult);
        ResolveResult rr = (ResolveResult) o;
        assertSame(parent, rr.getResolvedObj());
        assertEquals(new CompositeName("x/y"), rr.getRemainingName());
    }

    @Test
    public void testReferenceWithoutNns() throws Exception {
        Reference ref = new Reference("java.lang.String");
        bind(base.append("r"), ref);
        Object o = store.lookup(new CompositeName("r/x"));
        assertTrue(o instanceof ResolveResult);
        assertSame(ref, ((ResolveResult) o).getResolvedObj());
    }

    @Test
    public void testReferenceWithNns() throws Exception {
        Reference ref = new Reference("java.lang.String");
        ref.add(new StringRefAddr("nns", "something"));
        bind(base.append("rn"), ref);
        try {
            store.lookup(new CompositeName("rn/x"));
            fail();
        } catch (CannotProceedException e) {
            assertSame(ref, e.getResolvedObj());
            assertEquals(new CompositeName("rn/x"), e.getRemainingName());
        }
    }

    @Test
    public void testParentIsNamingContext() throws Exception {
        NamingContext ctx = new NamingContext(new CompositeName("nc"), store, null);
        bind(base.append("nc"), ctx);
        store.add(base.append("nc", "sub", "leaf"));
        Object o = store.lookup(new CompositeName("nc/sub"));
        assertTrue(o instanceof NamingContext);
        assertNotSame(ctx, o);
    }

    @Test
    public void testParentIsNamingContextNotFound() throws Exception {
        NamingContext ctx = new NamingContext(new CompositeName("nc2"), store, null);
        bind(base.append("nc2"), ctx);
        try {
            store.lookup(new CompositeName("nc2/missing"));
            fail();
        } catch (NameNotFoundException expected) {
        }
    }

    @Test
    public void testLowerNotParent() throws Exception {
        store.add(base.append("aaa"));
        try {
            store.lookup(new CompositeName("zzz"));
            fail();
        } catch (NameNotFoundException expected) {
        }
    }

    @Test
    public void testCeilingNotChild() throws Exception {
        store.add(base.append("zzz"));
        try {
            store.lookup(new CompositeName("aaa"));
            fail();
        } catch (NameNotFoundException expected) {
        }
    }

    @Test
    public void testIllegalStateException() throws Exception {
        services.put(base.append("ise"), new IllegalStateException("boom"));
        try {
            store.lookup(new CompositeName("ise"));
            fail();
        } catch (NameNotFoundException e) {
            assertTrue(e.getCause() instanceof IllegalStateException);
        }
    }

    @Test
    public void testSecurityException() throws Exception {
        services.put(base.append("se"), new SecurityException("sec"));
        try {
            store.lookup(new CompositeName("se"));
            fail();
        } catch (SecurityException expected) {
        }
    }

    @Test
    public void testOtherThrowable() throws Exception {
        services.put(base.append("rt"), new RuntimeException("rt"));
        try {
            store.lookup(new CompositeName("rt"));
            fail();
        } catch (NamingException e) {
            assertFalse(e instanceof NameNotFoundException);
        }
    }

    @Test
    public void testNoDereferenceViaPrivateAndPublic() throws Exception {
        ManagedReferenceFactory f = new ManagedReferenceFactory() {
            @Override
            public ManagedReference getReference() {
                return null;
            }
        };
        bind(base.append("nd"), f);
        assertSame(f, store.lookup(new CompositeName("nd"), false));
        Method m = ServiceBasedNamingStore.class.getDeclaredMethod("lookup", String.class, ServiceName.class, boolean.class);
        m.setAccessible(true);
        try {
            assertSame(f, m.invoke(store, "nd", base.append("nd"), false));
        } catch (InvocationTargetException e) {
            throw (Exception) e.getCause();
        }
    }
}
