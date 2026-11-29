package io.elasticjob.lite.internal.schedule;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class JobRegistry_getCurrentShardingTotalCount_0_0_Test {

    @Test
    public void assertReturnsZeroWhenAbsent() {
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount("absent_job_" + System.nanoTime()));
    }

    @Test
    public void assertReturnsValueWhenPresent() {
        String jobName = "present_job_" + System.nanoTime();
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 10);
        assertEquals(10, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 0);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void assertReturnsValueViaReflection() throws Exception {
        String jobName = "reflect_job_" + System.nanoTime();
        Field field = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        field.setAccessible(true);
        Map<String, Integer> map = (Map<String, Integer>) field.get(JobRegistry.getInstance());
        map.put(jobName, 5);
        assertEquals(5, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
        map.remove(jobName);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
    }
}
