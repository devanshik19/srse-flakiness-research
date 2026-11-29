package io.elasticjob.lite.internal.schedule;

import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class JobRegistry_getCurrentShardingTotalCount_0_0_Test {
    
    private JobRegistry newRegistry() throws Exception {
        Constructor<JobRegistry> c = JobRegistry.class.getDeclaredConstructor();
        c.setAccessible(true);
        return c.newInstance();
    }
    
    @Test
    public void assertReturnsZeroWhenAbsent() throws Exception {
        assertEquals(0, newRegistry().getCurrentShardingTotalCount("absent_job"));
    }
    
    @Test
    public void assertReturnsValueWhenPresent() throws Exception {
        JobRegistry registry = newRegistry();
        registry.setCurrentShardingTotalCount("test_job", 10);
        assertEquals(10, registry.getCurrentShardingTotalCount("test_job"));
        registry.setCurrentShardingTotalCount("test_job", 0);
        assertEquals(0, registry.getCurrentShardingTotalCount("test_job"));
    }
    
    @Test
    @SuppressWarnings("unchecked")
    public void assertReturnsValueViaReflectionMap() throws Exception {
        JobRegistry registry = newRegistry();
        Field f = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        f.setAccessible(true);
        ((Map<String, Integer>) f.get(registry)).put("job_x", 5);
        assertEquals(5, registry.getCurrentShardingTotalCount("job_x"));
        assertEquals(0, registry.getCurrentShardingTotalCount("job_y"));
    }
    
    @Test
    public void assertSingletonInstance() {
        String jobName = "singleton_job_" + System.nanoTime();
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 3);
        assertEquals(3, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
        JobRegistry.getInstance().shutdown(jobName);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(jobName));
    }
}
