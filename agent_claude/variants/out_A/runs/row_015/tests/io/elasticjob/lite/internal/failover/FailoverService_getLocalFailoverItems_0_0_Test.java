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
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class FailoverService_getLocalFailoverItems_0_0_Test {
    
    private static final String JOB_NAME = "failover_getLocalFailoverItems_0_0_job";
    
    @Mock
    private CoordinatorRegistryCenter regCenter;
    
    @Mock
    private JobScheduleController jobScheduleController;
    
    @Mock
    private JobNodeStorage jobNodeStorage;
    
    @Mock
    private ShardingService shardingService;
    
    private FailoverService failoverService;
    
    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        JobRegistry.getInstance().shutdown(JOB_NAME);
        failoverService = new FailoverService(regCenter, JOB_NAME);
        setField("jobNodeStorage", jobNodeStorage);
        setField("shardingService", shardingService);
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
    public void testShutdownWhenNothingRegistered() {
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void testShutdownWhenOnlyInstanceAdded() {
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        assertEquals(Collections.<Integer>emptyList(), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void testShutdownWhenOnlyScheduleRegistered() {
        JobRegistry.getInstance().registerJob(JOB_NAME, jobScheduleController, regCenter);
        assertEquals(Collections.<Integer>emptyList(), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void testGetLocalFailoverItems() {
        JobRegistry.getInstance().registerJob(JOB_NAME, jobScheduleController, regCenter);
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Arrays.asList("3", "0", "1", "2"));
        when(jobNodeStorage.isJobNodeExisted("sharding/0/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/1/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/2/failover")).thenReturn(false);
        when(jobNodeStorage.isJobNodeExisted("sharding/3/failover")).thenReturn(true);
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/0/failover")).thenReturn("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/1/failover")).thenReturn("127.0.0.1@-@1");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/3/failover")).thenReturn("127.0.0.1@-@0");
        List<Integer> result = failoverService.getLocalFailoverItems();
        assertEquals(Arrays.asList(0, 3), result);
        verify(jobNodeStorage).getJobNodeChildrenKeys("sharding");
        verify(jobNodeStorage, never()).getJobNodeDataDirectly("sharding/2/failover");
    }
    
    @Test
    public void testGetLocalFailoverItemsEmptySharding() {
        JobRegistry.getInstance().registerJob(JOB_NAME, jobScheduleController, regCenter);
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage).getJobNodeChildrenKeys("sharding");
    }
}
