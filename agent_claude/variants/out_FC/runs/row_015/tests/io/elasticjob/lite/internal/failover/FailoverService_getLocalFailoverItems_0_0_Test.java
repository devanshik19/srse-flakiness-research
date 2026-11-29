package io.elasticjob.lite.internal.failover;

import io.elasticjob.lite.api.strategy.JobInstance;
import io.elasticjob.lite.internal.schedule.JobRegistry;
import io.elasticjob.lite.internal.schedule.JobScheduleController;
import io.elasticjob.lite.internal.sharding.ShardingService;
import io.elasticjob.lite.internal.storage.JobNodeStorage;
import io.elasticjob.lite.reg.base.CoordinatorRegistryCenter;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public final class FailoverService_getLocalFailoverItems_0_0_Test {

    private static final String JOB = "fs_local_failover_test_job";

    private Object originalRegistry;

    private Field instanceField;

    private JobNodeStorage jobNodeStorage;

    private FailoverService failoverService;

    @Before
    public void setUp() throws Exception {
        instanceField = JobRegistry.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        originalRegistry = instanceField.get(null);
        Constructor<JobRegistry> c = JobRegistry.class.getDeclaredConstructor();
        c.setAccessible(true);
        instanceField.set(null, c.newInstance());
        failoverService = new FailoverService(null, JOB);
        jobNodeStorage = Mockito.mock(JobNodeStorage.class);
        setField("jobNodeStorage", jobNodeStorage);
        setField("shardingService", Mockito.mock(ShardingService.class));
    }

    @After
    public void tearDown() throws Exception {
        instanceField.set(null, originalRegistry);
    }

    private void setField(final String name, final Object value) throws Exception {
        Field f = FailoverService.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(failoverService, value);
    }

    private void register() {
        JobRegistry.getInstance().registerJob(JOB, Mockito.mock(JobScheduleController.class), Mockito.mock(CoordinatorRegistryCenter.class));
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
    }

    @Test
    public void assertEmptyWhenNotRegistered() {
        List<Integer> result = failoverService.getLocalFailoverItems();
        assertTrue(result.isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }

    @Test
    public void assertEmptyWhenOnlySchedulerRegistered() {
        JobRegistry.getInstance().registerJob(JOB, Mockito.mock(JobScheduleController.class), Mockito.mock(CoordinatorRegistryCenter.class));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
    }

    @Test
    public void assertEmptyWhenOnlyInstanceRegistered() {
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
    }

    @Test
    public void assertGetLocalFailoverItems() {
        register();
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Arrays.asList("2", "0", "1", "3"));
        when(jobNodeStorage.isJobNodeExisted("sharding/0/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/1/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/2/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/3/failover")).thenReturn(false);
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/0/failover")).thenReturn("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/1/failover")).thenReturn("127.0.0.1@-@1");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/2/failover")).thenReturn("127.0.0.1@-@0");
        assertEquals(Arrays.asList(0, 2), failoverService.getLocalFailoverItems());
    }

    @Test
    public void assertGetLocalFailoverItemsWhenNoChildren() {
        register();
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
    }
}
