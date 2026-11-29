package io.elasticjob.lite.internal.schedule;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class JobRegistry_getCurrentShardingTotalCount_0_0_Test {
    
    private static final String JOB = "JobRegistry_getCurrentShardingTotalCount_0_0_Test_job";
    
    private Object originalInstance;
    
    private Map<String, Integer> originalCounts;
    
    private Map<String, Integer> countMap;
    
    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        Field instanceField = JobRegistry.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        originalInstance = instanceField.get(null);
        Field mapField = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        mapField.setAccessible(true);
        countMap = (Map<String, Integer>) mapField.get(JobRegistry.getInstance());
        originalCounts = new HashMap<>(countMap);
        countMap.remove(JOB);
    }
    
    @After
    public void tearDown() throws Exception {
        countMap.clear();
        countMap.putAll(originalCounts);
        Field instanceField = JobRegistry.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, originalInstance);
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenAbsent() {
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenPresent() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 10);
        assertEquals(10, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenZero() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 0);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountUpdated() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 3);
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 5);
        assertEquals(5, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB + "_other"));
    }
}
