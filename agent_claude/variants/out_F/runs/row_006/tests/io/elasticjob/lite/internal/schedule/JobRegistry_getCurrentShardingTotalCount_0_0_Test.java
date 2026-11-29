package io.elasticjob.lite.internal.schedule;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;

public class JobRegistry_getCurrentShardingTotalCount_0_0_Test {
    
    private String uniqueName() {
        return "job_" + UUID.randomUUID();
    }
    
    @Test
    public void assertReturnZeroWhenAbsent() {
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(uniqueName()));
    }
    
    @Test
    public void assertReturnValueWhenPresent() {
        String name = uniqueName();
        JobRegistry.getInstance().setCurrentShardingTotalCount(name, 10);
        assertEquals(10, JobRegistry.getInstance().getCurrentShardingTotalCount(name));
    }
    
    @Test
    public void assertReturnZeroWhenSetZero() {
        String name = uniqueName();
        JobRegistry.getInstance().setCurrentShardingTotalCount(name, 0);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(name));
    }
    
    @Test
    public void assertOverwrite() {
        String name = uniqueName();
        JobRegistry.getInstance().setCurrentShardingTotalCount(name, 3);
        JobRegistry.getInstance().setCurrentShardingTotalCount(name, 7);
        assertEquals(7, JobRegistry.getInstance().getCurrentShardingTotalCount(name));
    }
    
    @SuppressWarnings("unchecked")
    @Test
    public void assertViaReflectionMap() throws Exception {
        String name = uniqueName();
        Field field = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        field.setAccessible(true);
        Map<String, Integer> map = (Map<String, Integer>) field.get(JobRegistry.getInstance());
        map.put(name, 5);
        assertEquals(5, JobRegistry.getInstance().getCurrentShardingTotalCount(name));
        map.remove(name);
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(name));
    }
}
