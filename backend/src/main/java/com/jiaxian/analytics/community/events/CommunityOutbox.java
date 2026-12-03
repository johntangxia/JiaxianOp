package com.jiaxian.analytics.community.events;

import com.jiaxian.analytics.community.CommunityTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class CommunityOutbox {
    private final JdbcTemplate jdbc;
    public CommunityOutbox(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void append(String key, long member, String type, Long content, Long reference, String payload) {
        jdbc.update("""
            INSERT INTO community_outbox(event_key,member_id,event_type,content_id,reference_id,occurred_at,payload)
            VALUES (?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE processed=processed
            """, key, member, type, content, reference, CommunityTime.now(), payload);
    }
}
