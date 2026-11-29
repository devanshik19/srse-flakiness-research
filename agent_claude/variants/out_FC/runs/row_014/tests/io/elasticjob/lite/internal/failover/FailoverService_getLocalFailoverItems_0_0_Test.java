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

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class FailoverService_getLocalFailoverItems_0_0_Test {
    
    private static final String JOB = "test_job_glfi_0_0";
    
    private Object originalRegistry;
    
    private JobNodeStorage jobNodeStorage;
    
    private FailoverService failoverService;
    
    private Field instanceField() throws Exception {
        Field f = JobRegistry.class.getDeclaredField("instance");
        f.setAccessible(true);
        return f;
    }
    
    @Before
    public void setUp() throws Exception {
        Field f = instanceField();
        originalRegistry = f.get(null);
        Constructor<JobRegistry> c = JobRegistry.class.getDeclaredConstructor();
        c.setAccessible(true);
        f.set(null, c.newInstance());
        failoverService = new FailoverService(null, JOB);
        jobNodeStorage = mock(JobNodeStorage.class);
        setField(failoverService, "jobNodeStorage", jobNodeStorage);
        setField(failoverService, "shardingService", mock(ShardingService.class));
    }
    
    @After
    public void tearDown() throws Exception {
        instanceField().set(null, originalRegistry);
    }
    
    private static void setField(final Object target, final String name, final Object value) throws Exception {
        Field f = FailoverService.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
    
    @Test
    public void testShutdownNoSchedulerNoInstance() {
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void testShutdownInstanceOnly() {
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void testShutdownSchedulerOnly() {
        JobRegistry.getInstance().registerJob(JOB, mock(JobScheduleController.class), mock(CoordinatorRegistryCenter.class));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void testGetLocalFailoverItems() {
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        JobRegistry.getInstance().registerJob(JOB, mock(JobScheduleController.class), mock(CoordinatorRegistryCenter.class));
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
    public void testGetLocalFailoverItemsEmpty() {
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        JobRegistry.getInstance().registerJob(JOB, mock(JobScheduleController.class), mock(CoordinatorRegistryCenter.class));
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
    }
}
