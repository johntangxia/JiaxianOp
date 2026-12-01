package com.jiaxian.analytics.management;

import com.jiaxian.analytics.growth.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
public class ManagementTaskService {
    private final GrowthService growth;
    private final ManagementSettingsRepository settings;
    private final JdbcTemplate jdbc;
    private final Clock clock;
    public ManagementTaskService(GrowthService growth,ManagementSettingsRepository settings,JdbcTemplate jdbc,Clock clock) {
        this.growth=growth;this.settings=settings;this.jdbc=jdbc;this.clock=clock;
    }
    public record Review(String summary,Double baselineValue,Double currentValue,double targetValue,LocalDateTime reviewedAt) {}
    public record ManagedTask(TaskView view,boolean overdue,boolean needsReview,Review review) {}
    public record Tasks(LocalDate taskAsOf,long doing,long pendingReview,long overdue,long total,List<ManagedTask> tasks) {}
    public Tasks tasks(String department) {
        var owners=settings.owners();
        List<TaskView> all=new ArrayList<>();
        TaskList page=growth.tasks(null,100,0,null);
        all.addAll(page.tasks());
        for(int offset=100;offset<page.total();offset+=100) all.addAll(growth.tasks(null,100,offset,page.asOf()).tasks());
        var reviews=activeReviews();
        List<ManagedTask> selected=new ArrayList<>();
        for(var view:all) {
            var task=view.task();
            if(task.getStatus()==TaskStatus.CANCELLED) continue;
            if(department!=null&&!department.isBlank()) {
                boolean matches=task.getEntityType()==GrowthEntityType.CHANNEL&&department.equals(owners.get(task.getEntityId()))
                    ||task.getEntityType()==GrowthEntityType.DEPARTMENT&&department.equals(task.getEntityName());
                if(!matches) continue;
            }
            Review review=reviews.get(task.getId());
            selected.add(new ManagedTask(view,isOverdue(task,page.asOf()),task.getStatus()==TaskStatus.DONE&&review==null,review));
        }
        selected.sort(Comparator.comparing(ManagedTask::overdue).reversed()
            .thenComparing(ManagedTask::needsReview,Comparator.reverseOrder())
            .thenComparing(t->t.view().task().getId(),Comparator.reverseOrder()));
        return new Tasks(page.asOf(),selected.stream().filter(t->t.view().task().getStatus()==TaskStatus.DOING).count(),
            selected.stream().filter(ManagedTask::needsReview).count(),selected.stream().filter(ManagedTask::overdue).count(),
            selected.size(),selected);
    }
    public static boolean isOverdue(GrowthTask task,LocalDate asOf) {
        return task.getDueDate()!=null&&task.getDueDate().isBefore(asOf)
            &&(task.getStatus()==TaskStatus.TODO||task.getStatus()==TaskStatus.DOING);
    }
    private Map<Long,Review> activeReviews() {
        Map<Long,Review> result=new HashMap<>();
        jdbc.query("SELECT r.* FROM growth_task_review r JOIN growth_task t ON t.id=r.task_id AND t.updated_at=r.completion_version WHERE t.status='DONE'",
            (org.springframework.jdbc.core.RowCallbackHandler)rs->result.put(rs.getLong("task_id"),new Review(rs.getString("summary"),
                (Double)rs.getObject("baseline_value"),(Double)rs.getObject("current_value"),rs.getDouble("target_value"),rs.getTimestamp("reviewed_at").toLocalDateTime())));
        return result;
    }
    public Review review(long id) { return activeReviews().get(id); }
    @Transactional
    public Review saveReview(long id,String summary) {
        if(summary==null||summary.isBlank()||summary.length()>2000) throw new IllegalArgumentException("复盘说明须为 1–2000 字");
        var versions=jdbc.query("SELECT updated_at,status FROM growth_task WHERE id=? FOR UPDATE",
            (rs,i)->Map.entry(rs.getTimestamp(1),rs.getString(2)),id);
        if(versions.isEmpty()) throw new IllegalArgumentException("任务不存在");
        if(!versions.get(0).getValue().equals("DONE")) throw new IllegalArgumentException("完成任务后才能复盘");
        var detail=growth.task(id,null);
        var view=detail.view();
        LocalDateTime now=LocalDateTime.now(clock);
        jdbc.update("DELETE FROM growth_task_review WHERE task_id=? AND completion_version=?",id,versions.get(0).getKey());
        jdbc.update("INSERT INTO growth_task_review(task_id,completion_version,summary,baseline_value,current_value,target_value,reviewed_at) VALUES (?,?,?,?,?,?,?)",
            id,versions.get(0).getKey(),summary.trim(),view.task().getBaselineValue(),view.currentValue(),view.task().getTargetValue(),now);
        return new Review(summary.trim(),view.task().getBaselineValue(),view.currentValue(),view.task().getTargetValue(),now);
    }
}
