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
import org.unitils.util.ReflectionUtils;

import java.util.Arrays;
import java.util.Collections;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public final class FailoverService_getLocalFailoverItems_0_0_Test {
    
    private static final String JOB = "failover_local_items_job";
    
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
    public void setUp() throws NoSuchFieldException {
        MockitoAnnotations.initMocks(this);
        failoverService = new FailoverService(null, JOB);
        ReflectionUtils.setFieldValue(failoverService, "jobNodeStorage", jobNodeStorage);
        ReflectionUtils.setFieldValue(failoverService, "shardingService", shardingService);
        JobRegistry.getInstance().shutdown(JOB);
    }
    
    @After
    public void tearDown() {
        JobRegistry.getInstance().shutdown(JOB);
    }
    
    @Test
    public void assertShutdownWhenNothingRegistered() {
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void assertShutdownWhenOnlyInstanceRegistered() {
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void assertShutdownWhenOnlySchedulerRegistered() {
        JobRegistry.getInstance().registerJob(JOB, jobScheduleController, regCenter);
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys(anyString());
    }
    
    @Test
    public void assertGetLocalFailoverItems() {
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        JobRegistry.getInstance().registerJob(JOB, jobScheduleController, regCenter);
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Arrays.asList("3", "0", "1", "2"));
        when(jobNodeStorage.isJobNodeExisted("sharding/0/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/1/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/2/failover")).thenReturn(false);
        when(jobNodeStorage.isJobNodeExisted("sharding/3/failover")).thenReturn(true);
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/0/failover")).thenReturn("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/1/failover")).thenReturn("127.0.0.1@-@1");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/3/failover")).thenReturn("127.0.0.1@-@0");
        assertThat(failoverService.getLocalFailoverItems(), is(Arrays.asList(0, 3)));
        verify(jobNodeStorage, never()).getJobNodeDataDirectly("sharding/2/failover");
    }
    
    @Test
    public void assertGetLocalFailoverItemsWhenNoItems() {
        JobRegistry.getInstance().addJobInstance(JOB, new JobInstance("127.0.0.1@-@0"));
        JobRegistry.getInstance().registerJob(JOB, jobScheduleController, regCenter);
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertThat(failoverService.getLocalFailoverItems(), is(Collections.<Integer>emptyList()));
        verify(jobNodeStorage).getJobNodeChildrenKeys("sharding");
    }
}
