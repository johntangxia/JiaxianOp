package com.jiaxian.analytics.community.security;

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
    private final JdbcTemplate jdbc;
    private final EmployeeRepository employees;
    private final AccountRepository accounts;

    public CommunityIdentityStore(JdbcTemplate jdbc, EmployeeRepository employees, AccountRepository accounts) {
        this.jdbc = jdbc;
        this.employees = employees;
        this.accounts = accounts;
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
