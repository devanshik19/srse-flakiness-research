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
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

public final class FailoverService_getLocalFailoverItems_0_0_Test {
    
    private static final String JOB_NAME = "failover_getLocalFailoverItems_0_0_job";
    
    private static final String[] MAP_FIELDS = {"schedulerMap", "regCenterMap", "jobInstanceMap", "jobRunningMap", "currentShardingTotalCountMap"};
    
    private final Map<String, Object> savedValues = new HashMap<>();
    
    private JobNodeStorage jobNodeStorage;
    
    private FailoverService failoverService;
    
    @SuppressWarnings("unchecked")
    private Map<String, Object> getMap(final String fieldName) throws Exception {
        Field field = JobRegistry.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (Map<String, Object>) field.get(JobRegistry.getInstance());
    }
    
    private void setField(final Object target, final String name, final Object value) throws Exception {
        Field field = FailoverService.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
    
    @Before
    public void setUp() throws Exception {
        for (String each : MAP_FIELDS) {
            Map<String, Object> map = getMap(each);
            savedValues.put(each, map.get(JOB_NAME));
            map.remove(JOB_NAME);
        }
        jobNodeStorage = mock(JobNodeStorage.class);
        failoverService = new FailoverService(null, JOB_NAME);
        setField(failoverService, "jobNodeStorage", jobNodeStorage);
        setField(failoverService, "shardingService", mock(ShardingService.class));
    }
    
    @After
    public void tearDown() throws Exception {
        for (String each : MAP_FIELDS) {
            Map<String, Object> map = getMap(each);
            Object value = savedValues.get(each);
            if (null == value) {
                map.remove(JOB_NAME);
            } else {
                map.put(JOB_NAME, value);
            }
        }
    }
    
    private void registerRunning(final String instanceId) throws Exception {
        getMap("schedulerMap").put(JOB_NAME, mock(JobScheduleController.class));
        getMap("regCenterMap").put(JOB_NAME, mock(CoordinatorRegistryCenter.class));
        getMap("jobInstanceMap").put(JOB_NAME, new JobInstance(instanceId));
    }
    
    @Test
    public void assertGetLocalFailoverItemsIfShutdown() {
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verifyZeroInteractions(jobNodeStorage);
    }
    
    @Test
    public void assertGetLocalFailoverItemsIfOnlyJobInstanceMissing() throws Exception {
        getMap("schedulerMap").put(JOB_NAME, mock(JobScheduleController.class));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verifyZeroInteractions(jobNodeStorage);
    }
    
    @Test
    public void assertGetLocalFailoverItemsIfOnlySchedulerMissing() throws Exception {
        getMap("jobInstanceMap").put(JOB_NAME, new JobInstance("127.0.0.1@-@0"));
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verifyZeroInteractions(jobNodeStorage);
    }
    
    @Test
    public void assertGetLocalFailoverItems() throws Exception {
        registerRunning("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Arrays.asList("2", "0", "1", "3"));
        when(jobNodeStorage.isJobNodeExisted("sharding/0/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/1/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/2/failover")).thenReturn(true);
        when(jobNodeStorage.isJobNodeExisted("sharding/3/failover")).thenReturn(false);
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/0/failover")).thenReturn("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/1/failover")).thenReturn("127.0.0.1@-@1");
        when(jobNodeStorage.getJobNodeDataDirectly("sharding/2/failover")).thenReturn("127.0.0.1@-@0");
        assertEquals(Arrays.asList(0, 2), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertGetLocalFailoverItemsWhenNoItems() throws Exception {
        registerRunning("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
    }
}
