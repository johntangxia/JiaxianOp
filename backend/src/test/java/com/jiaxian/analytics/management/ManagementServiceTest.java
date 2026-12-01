package com.jiaxian.analytics.management;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.ArrayList;
import static org.assertj.core.api.Assertions.*;
import com.jiaxian.analytics.growth.*;

class ManagementServiceTest {
    @Test void distinguishesMissingHistoryAndZeroBaseline() {
        var list=new ArrayList<ManagementReport.Metric>();
        var day=LocalDate.of(2026,9,1);
        ManagementService.add(list,"pv","PV",10d,0d,day,day,true,true);
        assertThat(list.get(0).delta()).isEqualTo(10d);
        assertThat(list.get(0).deltaRate()).isNull();
        ManagementService.add(list,"pv","PV",10d,5d,day,day,true,false);
        assertThat(list.get(1).previousValue()).isNull();
        assertThat(ManagementService.ratio(0,0)).isNull();
    }
    @Test void overdueExcludesCompletedAndDueToday() {
        var day=LocalDate.of(2026,9,1);
        var task=GrowthTask.builder().status(TaskStatus.DOING).dueDate(day).build();
        assertThat(ManagementTaskService.isOverdue(task,day)).isFalse();
        assertThat(ManagementTaskService.isOverdue(task,day.plusDays(1))).isTrue();
        task.setStatus(TaskStatus.DONE);
        assertThat(ManagementTaskService.isOverdue(task,day.plusDays(1))).isFalse();
    }
}
