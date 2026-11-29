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

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class FailoverService_getLocalFailoverItems_0_0_Test {
    
    private static final String JOB_NAME = "failover_getLocalFailoverItems_test_job";
    
    private CoordinatorRegistryCenter regCenter;
    
    private JobScheduleController jobScheduleController;
    
    private JobNodeStorage jobNodeStorage;
    
    private FailoverService failoverService;
    
    @Before
    public void setUp() throws Exception {
        regCenter = mock(CoordinatorRegistryCenter.class);
        jobScheduleController = mock(JobScheduleController.class);
        jobNodeStorage = mock(JobNodeStorage.class);
        failoverService = new FailoverService(regCenter, JOB_NAME);
        setField("jobNodeStorage", jobNodeStorage);
        setField("shardingService", mock(ShardingService.class));
        JobRegistry.getInstance().shutdown(JOB_NAME);
    }
    
    @After
    public void tearDown() {
        JobRegistry.getInstance().shutdown(JOB_NAME);
    }
    
    private void setField(final String name, final Object value) throws Exception {
        Field field = FailoverService.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(failoverService, value);
    }
    
    @Test
    public void assertShutdownWhenNothingRegistered() {
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertShutdownWhenOnlyInstanceRegistered() {
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        assertEquals(Collections.<Integer>emptyList(), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertShutdownWhenOnlySchedulerRegistered() {
        JobRegistry.getInstance().registerJob(JOB_NAME, jobScheduleController, regCenter);
        assertEquals(Collections.<Integer>emptyList(), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertGetLocalFailoverItems() {
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        JobRegistry.getInstance().registerJob(JOB_NAME, jobScheduleController, regCenter);
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Arrays.asList("3", "0", "1", "2"));
        when(jobNodeStorage.isJobNodeExisted("sharding/0/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/1/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/2/failover")).thenReturn(false);
        when(jobNodeStorage.isJobNodeExisted("sharding/3/failover")).thenReturn(true);
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/0/failover")).thenReturn("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/1/failover")).thenReturn("127.0.0.1@-@1");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/3/failover")).thenReturn("127.0.0.1@-@0");
        assertEquals(Arrays.asList(0, 3), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage).getJobNodeChildrenKeys("sharding");
        verify(jobNodeStorage, never()).getJobNodeDataDirectly("sharding/2/failover");
    }
    
    @Test
    public void assertGetLocalFailoverItemsWhenNoItems() {
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        JobRegistry.getInstance().registerJob(JOB_NAME, jobScheduleController, regCenter);
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage).getJobNodeChildrenKeys("sharding");
    }
}
