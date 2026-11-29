package io.elasticjob.lite.internal.schedule;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;

public final class JobRegistry_getCurrentShardingTotalCount_0_0_Test {
    
    private String uniqueJob() {
        return "test_job_" + UUID.randomUUID();
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenAbsent() {
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(uniqueJob()));
    }
    
    @Test
    public void assertGetCurrentShardingTotalCountWhenPresent() {
        String jobName = uniqueJob();
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 10);
        assertEquals(10, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 0);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
    }
    
    @Test
    @SuppressWarnings("unchecked")
    public void assertGetCurrentShardingTotalCountViaReflection() throws Exception {
        String jobName = uniqueJob();
        Field field = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        field.setAccessible(true);
        Map<String, Integer> map = (Map<String, Integer>) field.get(JobRegistry.getInstance());
        map.put(jobName, 5);
        assertEquals(5, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
        map.remove(jobName);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
    }
}
