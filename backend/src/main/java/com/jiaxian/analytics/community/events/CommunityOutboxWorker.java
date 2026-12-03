package com.jiaxian.analytics.community.events;

import com.jiaxian.analytics.community.security.CommunityViewer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CommunityOutboxWorker {
    private static final Logger log = LoggerFactory.getLogger(CommunityOutboxWorker.class);
    private final JdbcTemplate jdbc;
    private final CommunityProjector projector;
    private final CommunityViewer viewers;

    public CommunityOutboxWorker(JdbcTemplate jdbc, CommunityProjector projector, CommunityViewer viewers) {
        this.jdbc = jdbc;
        this.projector = projector;
        this.viewers = viewers;
    }

    @Scheduled(fixedDelayString = "${community.projection.delay-ms:1000}")
    public void projectPending() {
        if (!viewers.enabled()) return;
        for (long id : jdbc.queryForList("""
            SELECT id FROM community_outbox WHERE processed=FALSE ORDER BY id LIMIT 200
            """, Long.class)) {
            try { projector.project(id); }
            catch (RuntimeException error) { log.warn("Community event {} is pending retry", id, error); }
        }
    }
}
