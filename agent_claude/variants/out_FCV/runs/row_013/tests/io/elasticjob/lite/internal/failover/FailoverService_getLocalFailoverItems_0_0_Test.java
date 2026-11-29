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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public final class FailoverService_getLocalFailoverItems_0_0_Test {
    
    private static final String JOB_NAME = "failover_getLocalFailoverItems_0_0_job";
    
    private static final String[] MAP_FIELDS = {"schedulerMap", "regCenterMap", "jobInstanceMap", "jobRunningMap", "currentShardingTotalCountMap"};
    
    private final Map<String, Object> savedEntries = new HashMap<>();
    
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
            Object value = map.remove(JOB_NAME);
            if (null != value) {
                savedEntries.put(each, value);
            }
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
            map.remove(JOB_NAME);
            if (savedEntries.containsKey(each)) {
                map.put(JOB_NAME, savedEntries.get(each));
            }
        }
    }
    
    private void registerScheduler() throws Exception {
        getMap("schedulerMap").put(JOB_NAME, mock(JobScheduleController.class));
    }
    
    private void registerInstance(final String id) throws Exception {
        getMap("jobInstanceMap").put(JOB_NAME, new JobInstance(id));
    }
    
    @Test
    public void assertShutdownWhenNothingRegistered() {
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertShutdownWhenOnlyInstanceRegistered() throws Exception {
        registerInstance("127.0.0.1@-@0");
        assertEquals(Collections.<Integer>emptyList(), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertShutdownWhenOnlySchedulerRegistered() throws Exception {
        registerScheduler();
        assertEquals(Collections.<Integer>emptyList(), failoverService.getLocalFailoverItems());
        verify(jobNodeStorage, never()).getJobNodeChildrenKeys("sharding");
    }
    
    @Test
    public void assertGetLocalFailoverItems() throws Exception {
        registerScheduler();
        registerInstance("127.0.0.1@-@0");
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
    public void assertGetLocalFailoverItemsWhenNoSharding() throws Exception {
        registerScheduler();
        registerInstance("127.0.0.1@-@0");
        when(jobNodeStorage.getJobNodeChildrenKeys("sharding")).thenReturn(Collections.<String>emptyList());
        assertTrue(failoverService.getLocalFailoverItems().isEmpty());
        verify(jobNodeStorage).getJobNodeChildrenKeys("sharding");
    }
}
