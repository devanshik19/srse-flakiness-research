package io.elasticjob.lite.internal.schedule;

import org.junit.Test;

import java.util.UUID;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class JobRegistry_getCurrentShardingTotalCount_0_0_Test {
    
    private static String uniqueName(final String prefix) {
        return prefix + "_" + UUID.randomUUID().toString();
    }
    
    @Test
    public void assertReturnZeroWhenAbsent() {
        assertThat(JobRegistry.getInstance().getCurrentShardingTotalCount(uniqueName("absent_job")), is(0));
    }
    
    @Test
    public void assertReturnValueWhenPresent() {
        String jobName = uniqueName("present_job");
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 10);
        assertThat(JobRegistry.getInstance().getCurrentShardingTotalCount(jobName), is(10));
    }
    
    @Test
    public void assertReturnZeroValueWhenSetToZero() {
        String jobName = uniqueName("zero_job");
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 0);
        assertThat(JobRegistry.getInstance().getCurrentShardingTotalCount(jobName), is(0));
    }
    
    @Test
    public void assertReturnUpdatedValue() {
        String jobName = uniqueName("updated_job");
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 3);
        JobRegistry.getInstance().setCurrentShardingTotalCount(jobName, 7);
        assertThat(JobRegistry.getInstance().getCurrentShardingTotalCount(jobName), is(7));
    }
}
