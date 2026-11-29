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

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public final class FailoverService_getLocalFailoverItems_0_0_Test {

    private static final String JOB = "failover_getLocal_test_job_0_0";

    private static final String[] MAPS = {"schedulerMap", "regCenterMap", "jobInstanceMap", "jobRunningMap", "currentShardingTotalCountMap"};

    private final Map<String, Object> saved = new HashMap<>();

    private JobNodeStorage jobNodeStorage;

    private FailoverService failoverService;

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(final String name) throws Exception {
        Field f = JobRegistry.class.getDeclaredField(name);
        f.setAccessible(true);
        return (Map<String, Object>) f.get(JobRegistry.getInstance());
    }

    @Before
    public void setUp() throws Exception {
        for (String each : MAPS) {
            Map<String, Object> m = map(each);
            saved.put(each, m.get(JOB));
            m.remove(JOB);
        }
        jobNodeStorage = Mockito.mock(JobNodeStorage.class);
        failoverService = new FailoverService(Mockito.mock(CoordinatorRegistryCenter.class), JOB);
        Field f = FailoverService.class.getDeclaredField("jobNodeStorage");
        f.setAccessible(true);
        f.set(failoverService, jobNodeStorage);
        Field s = FailoverService.class.getDeclaredField("shardingService");
        s.setAccessible(true);
        s.set(failoverService, Mockito.mock(ShardingService.class));
    }

    @After
    public void tearDown() throws Exception {
        for (String each : MAPS) {
            Map<String, Object> m = map(each);
            Object v = saved.get(each);
            if (null == v) {
                m.remove(JOB);
            } else {
                m.put(JOB, v);
            }
        }
    }

    @Test
    public void testShutdownWhenNothingRegistered() {
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }

    @Test
    public void testShutdownWhenOnlyInstanceRegistered() {
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }

    @Test
    public void testShutdownWhenOnlySchedulerRegistered() throws Exception {
        map("schedulerMap").put(JOB, Mockito.mock(JobScheduleController.class));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }

    @Test
    public void testGetLocalFailoverItems() throws Exception {
        map("schedulerMap").put(JOB, Mockito.mock(JobScheduleController.class));
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Arrays.asList("3", "0", "1", "2"));
        when(jobNodeStorage.isJobNodeExisted("sharding/0/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/1/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/2/failover")).thenReturn(false);
        when(jobNodeStorage.isJobNodeExisted("sharding/3/failover")).thenReturn(true);
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/0/failover")).thenReturn("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/1/failover")).thenReturn("127.0.0.1@-@1");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/3/failover")).thenReturn("127.0.0.1@-@0");
        assertEquals(Arrays.asList(0, 3), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage, never()).getJobNodeDataDirectly("sharding/2/failover");
    }

    @Test
    public void testGetLocalFailoverItemsEmptySharding() throws Exception {
        map("schedulerMap").put(JOB, Mockito.mock(JobScheduleController.class));
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
    }
}
