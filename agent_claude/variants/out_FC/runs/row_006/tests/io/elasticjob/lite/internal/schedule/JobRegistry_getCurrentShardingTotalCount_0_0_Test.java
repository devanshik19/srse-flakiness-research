package io.elasticjob.lite.internal.schedule;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class JobRegistry_getCurrentShardingTotalCount_0_0_Test {
    
    private static final String JOB = "jobRegistry_getCurrentShardingTotalCount_test_job";
    
    private Map<String, Integer> map;
    
    private Map<String, Integer> backup;
    
    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        Field f = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        f.setAccessible(true);
        map = (Map<String, Integer>) f.get(JobRegistry.getInstance());
        backup = new HashMap<>(map);
        map.remove(JOB);
    }
    
    @After
    public void tearDown() {
        map.clear();
        map.putAll(backup);
    }
    
    @Test
    public void assertReturnsZeroWhenAbsent() {
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
    }
    
    @Test
    public void assertReturnsValueWhenPresent() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 10);
        assertEquals(10, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
    }
    
    @Test
    public void assertReturnsZeroWhenSetToZero() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 0);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
    }
    
    @Test
    public void assertUnaffectedByJobRunning() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 3);
        assertEquals(3, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 5);
        assertEquals(5, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
    }
}
