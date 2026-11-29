package io.elasticjob.lite.internal.schedule;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class JobRegistry_getCurrentShardingTotalCount_0_0_Test {
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenAbsent() {
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount("absent_job_gcstc_test"));
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenPresent() {
        JobRegistry.getInstance().setCurrentShardingTotalCount("present_job_gcstc_test", 10);
        assertEquals(10, JobRegistry.getInstance().getCurrentShardingTotalCount("present_job_gcstc_test"));
        JobRegistry.getInstance().setCurrentShardingTotalCount("present_job_gcstc_test", 0);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount("present_job_gcstc_test"));
    }
    
    @Test
    @SuppressWarnings("unchecked")
    public void assertGetCurrentShardingTotalCountViaReflection() throws Exception {
        Field field = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        field.setAccessible(true);
        Map<String, Integer> map = (Map<String, Integer>) field.get(JobRegistry.getInstance());
        map.put("reflect_job_gcstc_test", 3);
        assertEquals(3, JobRegistry.getInstance().getCurrentShardingTotalCount("reflect_job_gcstc_test"));
        map.remove("reflect_job_gcstc_test");
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount("reflect_job_gcstc_test"));
    }
}
