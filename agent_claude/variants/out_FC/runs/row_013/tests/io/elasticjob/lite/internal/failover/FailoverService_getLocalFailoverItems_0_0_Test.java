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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public final class FailoverService_getLocalFailoverItems_0_0_Test {
    
    private static final String JOB_NAME = "failover_getLocalFailoverItems_test_job";
    
    private Object originalRegistry;
    
    private JobNodeStorage jobNodeStorage;
    
    private FailoverService failoverService;
    
    private Field instanceField() throws Exception {
        Field field = JobRegistry.class.getDeclaredField("instance");
        field.setAccessible(true);
        return field;
    }
    
    @Before
    public void setUp() throws Exception {
        Field field = instanceField();
        originalRegistry = field.get(null);
        field.set(null, null);
        jobNodeStorage = Mockito.mock(JobNodeStorage.class);
        failoverService = new FailoverService(null, JOB_NAME);
        Field storageField = FailoverService.class.getDeclaredField("jobNodeStorage");
        storageField.setAccessible(true);
        storageField.set(failoverService, jobNodeStorage);
        Field shardingField = FailoverService.class.getDeclaredField("shardingService");
        shardingField.setAccessible(true);
        shardingField.set(failoverService, Mockito.mock(ShardingService.class));
    }
    
    @After
    public void tearDown() throws Exception {
        instanceField().set(null, originalRegistry);
    }
    
    @Test
    public void assertShutdownWhenNothingRegistered() {
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertShutdownWhenOnlyInstanceAdded() {
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertGetLocalFailoverItems() {
        JobRegistry.getInstance().registerJob(JOB_NAME, Mockito.mock(JobScheduleController.class), Mockito.mock(CoordinatorRegistryCenter.class));
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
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
    public void assertGetLocalFailoverItemsWhenEmpty() {
        JobRegistry.getInstance().registerJob(JOB_NAME, Mockito.mock(JobScheduleController.class), Mockito.mock(CoordinatorRegistryCenter.class));
        JobRegistry.getInstance().addJobInstance(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
    }
}
