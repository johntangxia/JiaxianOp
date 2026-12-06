package com.jiaxian.analytics.community.security;

import com.jiaxian.analytics.community.CommunityTime;
import com.jiaxian.analytics.domain.Account;
import com.jiaxian.analytics.domain.AccountType;
import com.jiaxian.analytics.domain.Employee;
import com.jiaxian.analytics.repository.AccountRepository;
import com.jiaxian.analytics.repository.EmployeeRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class CommunityIdentityStore {
    private static final String SAMPLE_AUTHOR = "seed:editorial-v2:ai-learning";
    private static final String FOLLOW_INITIALIZATION = "demo-follow-initialization";
    private final JdbcTemplate jdbc;
    private final EmployeeRepository employees;
    private final AccountRepository accounts;

    public CommunityIdentityStore(JdbcTemplate jdbc, EmployeeRepository employees, AccountRepository accounts) {
        this.jdbc = jdbc;
        this.employees = employees;
        this.accounts = accounts;
    }

    @Transactional
    public void createDemo(String subject, String name) {
        lockDemoFollowInitialization();
        long member = create(subject, name);
        initializeDemoFollows(member);
    }

    @Transactional
    public void initializeExistingDemoFollows() {
        lockDemoFollowInitialization();
        for (long member : jdbc.queryForList("SELECT employee_id FROM community_member WHERE subject LIKE 'demo:%'", Long.class)) {
            initializeDemoFollows(member);
        }
    }

    private void lockDemoFollowInitialization() {
        // Serialize cold-start backfill with the creation of demo sessions.
        jdbc.update("""
            INSERT INTO community_seed(seed_key,complete) VALUES (?,TRUE) ON DUPLICATE KEY UPDATE complete=complete
            """, FOLLOW_INITIALIZATION);
        jdbc.queryForObject("SELECT complete FROM community_seed WHERE seed_key=? FOR UPDATE", Boolean.class, FOLLOW_INITIALIZATION);
    }

    private void initializeDemoFollows(long member) {
        jdbc.queryForObject("SELECT employee_id FROM community_member WHERE employee_id=? FOR UPDATE", Long.class, member);
        jdbc.update("""
            INSERT INTO follow_relation(follower_employee_id,account_id,follow_time)
            SELECT ?, account_id, ? FROM community_member WHERE subject=?
              AND NOT EXISTS (SELECT 1 FROM follow_relation WHERE follower_employee_id=?)
            """, member, CommunityTime.now(), SAMPLE_AUTHOR, member);
    }

    @Transactional
    public long create(String subject, String name) {
        long person = employees.save(Employee.builder().name(name)
            .communityJoinDate(LocalDate.now(ZoneId.of("Asia/Shanghai"))).build()).getId();
        long account = accounts.save(Account.builder().name(name).type(AccountType.PERSONAL).build()).getId();
        jdbc.update("INSERT INTO account_member (employee_id,account_id) VALUES (?,?)", person, account);
        jdbc.update("INSERT INTO community_member(subject,employee_id,account_id,role) VALUES (?,?,?,'MEMBER')",
            subject, person, account);
        return person;
    }
}
