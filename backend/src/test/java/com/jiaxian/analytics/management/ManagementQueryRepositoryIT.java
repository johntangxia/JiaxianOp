package com.jiaxian.analytics.management;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class ManagementQueryRepositoryIT {
    @Autowired JdbcTemplate jdbc;
    @Autowired ManagementQueryRepository queries;
    @Autowired ManagementSettingsService settings;
    @Autowired ManagementService service;
    @Autowired ManagementTaskService tasks;
    long insert(String sql,Object...args) { return jdbc.queryForObject(sql,Long.class,args); }
    @Test void deduplicatesReadersAuthorsAndCommentsAcrossOwnedChannels() {
        long employee=insert("INSERT INTO employee(name) VALUES ('manager-it') RETURNING id");
        long coauthor=insert("INSERT INTO employee(name) VALUES ('manager-it-coauthor') RETURNING id");
        long account=insert("INSERT INTO account(name,type) VALUES ('manager-it','PERSONAL') RETURNING id");
        long first=insert("INSERT INTO channel(name,category) VALUES ('manager-it-A','领域频道') RETURNING id");
        long second=insert("INSERT INTO channel(name,category) VALUES ('manager-it-B','领域频道') RETURNING id");
        settings.saveOwner(first,"管理测试部"); settings.saveOwner(second,"管理测试部");
        settings.saveOwner(first,"管理测试部");
        for(int i=0;i<3;i++) {
            long content=insert("INSERT INTO content(type,channel_id,account_id,publish_time,popularity_weight) VALUES ('ARTICLE',?,?,'2018-09-10',1) RETURNING id",i==0?first:second,account);
            jdbc.update("INSERT INTO content_author(content_id,employee_id) VALUES (?,?)",content,employee);
            jdbc.update("INSERT INTO content_author(content_id,employee_id) VALUES (?,?)",content,coauthor);
            jdbc.update("INSERT INTO pv_log(content_id,viewer_employee_id,view_time) VALUES (?,?,'2018-09-15')",content,employee);
            jdbc.update("INSERT INTO comment(content_id,employee_id,create_time) VALUES (?,?,'2018-09-15')",content,employee);
        }
        jdbc.update("INSERT INTO active_action_log(employee_id,action_type,occur_time) VALUES (?,'LOGIN','2018-01-01'),(?,'LOGIN','2018-10-31')",employee,employee);
        var report=service.report("MONTH",LocalDate.parse("2018-09-01"),"管理测试部");
        assertThat(report.kpis().get(0).value()).isEqualTo(3d);
        assertThat(report.contributions().stream().mapToLong(c->c.delta()).sum()).isEqualTo(3);
        assertThat(report.kpis().get(1).value()).isEqualTo(1d);
        jdbc.update("INSERT INTO active_action_log(employee_id,action_type,occur_time) VALUES (?,'LOGIN','2098-10-31')",employee);
        var incomplete=service.report("QUARTER",LocalDate.parse("2098-10-01"),"管理测试部");
        assertThat(incomplete.available()).isFalse();
        assertThat(incomplete.contributions()).allMatch(c->c.delta()==null);
        var f=queries.figures(LocalDate.parse("2018-09-01"),LocalDate.parse("2018-09-30"),"管理测试部");
        assertThat(f.pv()).isEqualTo(3); assertThat(f.uv()).isEqualTo(1);
        assertThat(f.creators()).isEqualTo(2); assertThat(f.commenters()).isEqualTo(1); assertThat(f.interactions()).isEqualTo(3);
        assertThat(queries.figures(LocalDate.parse("2018-09-01"),LocalDate.parse("2018-09-30"),"不存在").pv()).isZero();
        jdbc.update("UPDATE content SET publish_time='2018-07-02' WHERE channel_id=?",first);
        assertThat(queries.figures(LocalDate.parse("2018-09-01"),LocalDate.parse("2018-09-30"),"管理测试部").creators()).isZero();
        jdbc.update("UPDATE content SET publish_time='2018-07-03' WHERE channel_id=?",first);
        assertThat(queries.figures(LocalDate.parse("2018-09-01"),LocalDate.parse("2018-09-30"),"管理测试部").creators()).isEqualTo(2);
        settings.saveOwner(first,"更名部门");
        assertThat(queries.figures(LocalDate.parse("2018-09-01"),LocalDate.parse("2018-09-30"),"更名部门").pv()).isEqualTo(1);
        settings.saveOwner(first,"管理测试部");
        var target=new ManagementSettingsRepository.Target("CHANNEL",first,"MONTH",LocalDate.parse("2018-09-01"),"PV",10);
        settings.saveTarget(target); settings.saveTarget(target);
        assertThat(settings.settings().targets().stream().filter(t->t.scopeId()==first).count()).isEqualTo(1);
        settings.saveOwner(first,null);
        assertThat(queries.figures(LocalDate.parse("2018-09-01"),LocalDate.parse("2018-09-30"),"管理测试部").pv()).isEqualTo(2);
    }
    @Test void rejectsInvalidTargetsAndUnknownOwners() {
        long composite=insert("INSERT INTO channel(name,category) VALUES ('manager-it-composite','综合频道') RETURNING id");
        var date=LocalDate.parse("2018-09-01");
        assertThatThrownBy(()->settings.saveOwner(-1,"未知部门")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(()->settings.saveTarget(new ManagementSettingsRepository.Target("OVERALL",0,null,date,"PV",1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(()->settings.saveTarget(new ManagementSettingsRepository.Target("OVERALL",0,"MONTH",date.plusDays(1),"PV",1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(()->settings.saveTarget(new ManagementSettingsRepository.Target("CHANNEL",composite,"MONTH",date,"PV",1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(()->settings.saveTarget(new ManagementSettingsRepository.Target("CHANNEL",composite,"MONTH",date,"CTR",1.1))).isInstanceOf(IllegalArgumentException.class);
        settings.saveTarget(new ManagementSettingsRepository.Target("CHANNEL",composite,"MONTH",date,"CTR",0.12));
        assertThat(settings.settings().targets()).anyMatch(t->t.scopeId()==composite&&t.targetValue()==0.12);
    }
    @Test void reviewIsIdempotentAndTaskEditsInvalidateSnapshot() {
        long task=insert("INSERT INTO growth_task(title,task_type,entity_type,metric,target_value,start_date,status,created_at,updated_at) VALUES ('review-it','OTHER','OVERALL','ACTIVE_USERS',5,'2018-01-01','DONE','2018-01-01','2018-01-02') RETURNING id");
        tasks.saveReview(task,"已核对趋势");
        tasks.saveReview(task,"补充复盘");
        assertThat(tasks.review(task).summary()).isEqualTo("补充复盘");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM growth_task_review WHERE task_id=?",Long.class,task)).isEqualTo(1);
        jdbc.update("UPDATE growth_task SET status='DOING',updated_at='2018-01-03' WHERE id=?",task);
        assertThat(tasks.review(task)).isNull();
        assertThatThrownBy(()->tasks.saveReview(task,"未完成")).isInstanceOf(IllegalArgumentException.class);
        jdbc.update("UPDATE growth_task SET status='DONE',updated_at='2018-01-04' WHERE id=?",task);
        assertThat(tasks.review(task)).isNull();
        tasks.saveReview(task,"重新完成复盘");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM growth_task_review WHERE task_id=?",Long.class,task)).isEqualTo(2);
    }
}
