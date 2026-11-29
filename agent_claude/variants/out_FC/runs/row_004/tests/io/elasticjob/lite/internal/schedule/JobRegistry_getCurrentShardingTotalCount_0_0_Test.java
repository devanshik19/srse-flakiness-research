package io.elasticjob.lite.internal.schedule;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class JobRegistry_getCurrentShardingTotalCount_0_0_Test {
    
    private static final String JOB_NAME = "JobRegistry_getCurrentShardingTotalCount_0_0_Test_job";
    
    private Map<String, Integer> map;
    
    private Integer originalValue;
    
    @SuppressWarnings("unchecked")
    @Before
    public void setUp() throws Exception {
        Field field = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        field.setAccessible(true);
        map = (Map<String, Integer>) field.get(JobRegistry.getInstance());
        originalValue = map.get(JOB_NAME);
        map.remove(JOB_NAME);
    }
    
    @After
    public void tearDown() {
        if (null == originalValue) {
            map.remove(JOB_NAME);
        } else {
            map.put(JOB_NAME, originalValue);
        }
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenAbsent() {
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB_NAME));
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenPresent() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB_NAME, 10);
        assertEquals(10, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB_NAME));
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenZero() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB_NAME, 0);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB_NAME));
    }
}
