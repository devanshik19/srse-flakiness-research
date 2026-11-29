package io.elasticjob.lite.internal.schedule;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public final class JobRegistry_getCurrentShardingTotalCount_0_0_Test {

    private static final String JOB = "JobRegistry_getCurrentShardingTotalCount_0_0_Test_job";

    private Map<String, Integer> backup;

    @SuppressWarnings("unchecked")
    private Map<String, Integer> getMap() throws Exception {
        Field field = JobRegistry.class.getDeclaredField("currentShardingTotalCountMap");
        field.setAccessible(true);
        return (Map<String, Integer>) field.get(JobRegistry.getInstance());
    }

    @Before
    public void setUp() throws Exception {
        backup = new HashMap<>(getMap());
    }

    @After
    public void tearDown() throws Exception {
        Map<String, Integer> map = getMap();
        map.clear();
        map.putAll(backup);
    }

    @Test
    public void assertGetCurrentShardingTotalCountWhenAbsent() {
        assertEquals(0, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB + "_absent"));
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
    public void assertGetCurrentShardingTotalCountAfterUpdate() {
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 3);
        JobRegistry.getInstance().setCurrentShardingTotalCount(JOB, 7);
        assertEquals(7, JobRegistry.getInstance().getCurrentShardingTotalCount(JOB));
    }
}
