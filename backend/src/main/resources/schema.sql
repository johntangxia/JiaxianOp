CREATE TABLE IF NOT EXISTS employee (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(100) NOT NULL,
    dept                VARCHAR(100),
    join_date           DATE,
    community_join_date DATE,
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS channel (
    id       BIGSERIAL PRIMARY KEY,
    name     VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    UNIQUE (name)
);

CREATE TABLE IF NOT EXISTS account (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(200) NOT NULL,
    type                VARCHAR(20) NOT NULL CHECK (type IN ('PERSONAL', 'TEAM')),
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS account_member (
    id                  BIGSERIAL PRIMARY KEY,
    account_id          BIGINT NOT NULL REFERENCES account(id),
    employee_id         BIGINT NOT NULL REFERENCES employee(id),
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS content (
    id                  BIGSERIAL PRIMARY KEY,
    type                VARCHAR(20) NOT NULL CHECK (type IN ('ARTICLE', 'VIDEO')),
    channel_id          BIGINT NOT NULL REFERENCES channel(id),
    account_id          BIGINT NOT NULL REFERENCES account(id),
    publish_time        TIMESTAMP NOT NULL,
    popularity_weight   DOUBLE PRECISION NOT NULL,
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS content_author (
    id                  BIGSERIAL PRIMARY KEY,
    content_id          BIGINT NOT NULL REFERENCES content(id),
    employee_id         BIGINT NOT NULL REFERENCES employee(id),
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS comment (
    id                  BIGSERIAL PRIMARY KEY,
    content_id          BIGINT NOT NULL REFERENCES content(id),
    employee_id         BIGINT NOT NULL REFERENCES employee(id),
    parent_comment_id   BIGINT REFERENCES comment(id),
    create_time         TIMESTAMP NOT NULL,
    simulation_batch_id VARCHAR(64)
);

CREATE INDEX IF NOT EXISTS idx_account_member_account ON account_member(account_id);
CREATE INDEX IF NOT EXISTS idx_account_member_employee ON account_member(employee_id);
CREATE INDEX IF NOT EXISTS idx_content_channel ON content(channel_id);
CREATE INDEX IF NOT EXISTS idx_content_account ON content(account_id);
CREATE INDEX IF NOT EXISTS idx_content_author_content ON content_author(content_id);
CREATE INDEX IF NOT EXISTS idx_content_author_employee ON content_author(employee_id);
CREATE INDEX IF NOT EXISTS idx_comment_content ON comment(content_id);
CREATE INDEX IF NOT EXISTS idx_comment_parent ON comment(parent_comment_id);

CREATE TABLE IF NOT EXISTS pv_log (
    id                  BIGSERIAL PRIMARY KEY,
    content_id          BIGINT NOT NULL REFERENCES content(id),
    viewer_employee_id  BIGINT NOT NULL REFERENCES employee(id),
    view_time           TIMESTAMP NOT NULL,
    entry_channel_id    BIGINT REFERENCES channel(id),
    source_type         VARCHAR(10),
    dwell_seconds       INTEGER,
    completed           BOOLEAN,
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS engagement_log (
    id                  BIGSERIAL PRIMARY KEY,
    content_id          BIGINT REFERENCES content(id),
    comment_id          BIGINT REFERENCES comment(id),
    actor_employee_id   BIGINT NOT NULL REFERENCES employee(id),
    action_type         VARCHAR(20) NOT NULL CHECK (action_type IN ('LIKE', 'SHARE', 'FAVORITE')),
    occur_time          TIMESTAMP NOT NULL,
    simulation_batch_id VARCHAR(64),
    CHECK (content_id IS NOT NULL OR comment_id IS NOT NULL)
);

CREATE TABLE IF NOT EXISTS active_action_log (
    id                  BIGSERIAL PRIMARY KEY,
    employee_id         BIGINT NOT NULL REFERENCES employee(id),
    action_type         VARCHAR(20) NOT NULL CHECK (action_type IN
        ('POST', 'COMMENT', 'LOGIN', 'SHARE', 'FAVORITE', 'LIKE', 'VIEW')),
    ref_id              BIGINT,
    occur_time          TIMESTAMP NOT NULL,
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS editorial_pick_log (
    id                  BIGSERIAL PRIMARY KEY,
    content_id          BIGINT NOT NULL REFERENCES content(id),
    pick_time           TIMESTAMP NOT NULL,
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS points_weight_config (
    id              BIGSERIAL PRIMARY KEY,
    action_type     VARCHAR(30) NOT NULL,
    category        VARCHAR(10) NOT NULL CHECK (category IN ('ACTIVE', 'PASSIVE')),
    weight          INT NOT NULL,
    effective_date  DATE NOT NULL,
    UNIQUE (action_type, effective_date)
);

CREATE TABLE IF NOT EXISTS points_ledger (
    id                  BIGSERIAL PRIMARY KEY,
    employee_id         BIGINT NOT NULL REFERENCES employee(id),
    action_type         VARCHAR(30) NOT NULL,
    category            VARCHAR(10) NOT NULL CHECK (category IN ('ACTIVE', 'PASSIVE')),
    points              INT NOT NULL,
    ref_id              BIGINT,
    occur_time          TIMESTAMP NOT NULL,
    simulation_batch_id VARCHAR(64)
);

CREATE INDEX IF NOT EXISTS idx_pv_log_content ON pv_log(content_id);
CREATE INDEX IF NOT EXISTS idx_pv_log_view_time ON pv_log(view_time);
CREATE INDEX IF NOT EXISTS idx_engagement_log_content ON engagement_log(content_id);
CREATE INDEX IF NOT EXISTS idx_engagement_log_comment ON engagement_log(comment_id);
CREATE INDEX IF NOT EXISTS idx_active_action_log_employee ON active_action_log(employee_id);
CREATE INDEX IF NOT EXISTS idx_editorial_pick_content ON editorial_pick_log(content_id);
CREATE INDEX IF NOT EXISTS idx_points_ledger_employee_time ON points_ledger(employee_id, occur_time);

CREATE TABLE IF NOT EXISTS pv_summary_daily (
    content_id   BIGINT NOT NULL REFERENCES content(id) ON DELETE CASCADE,
    summary_date DATE NOT NULL,
    pv_count     BIGINT NOT NULL,
    PRIMARY KEY (content_id, summary_date)
);

CREATE TABLE IF NOT EXISTS leaderboard_snapshot (
    period_type    VARCHAR(10) NOT NULL CHECK (period_type IN ('MONTH', 'YEAR')),
    period_value   VARCHAR(10) NOT NULL,
    rank_no        INT NOT NULL,
    employee_id    BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    points         BIGINT NOT NULL,
    active_points  BIGINT NOT NULL,
    passive_points BIGINT NOT NULL,
    PRIMARY KEY (period_type, period_value, employee_id)
);

CREATE INDEX IF NOT EXISTS idx_leaderboard_snapshot_rank
    ON leaderboard_snapshot(period_type, period_value, rank_no);

CREATE TABLE IF NOT EXISTS blogger_rfm_score (
    as_of_date         DATE NOT NULL,
    employee_id        BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    rank_no            INT NOT NULL,
    rolling_points_12m BIGINT NOT NULL,
    recency_days       INT,
    frequency          INT NOT NULL,
    monetary           BIGINT NOT NULL,
    r_score            INT NOT NULL,
    f_score            INT NOT NULL,
    m_score            INT NOT NULL,
    segment_label      VARCHAR(20) NOT NULL,
    churn_alert        BOOLEAN NOT NULL,
    PRIMARY KEY (as_of_date, employee_id)
);

CREATE TABLE IF NOT EXISTS churn_alert (
    alert_date      DATE NOT NULL,
    employee_id     BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    metric          VARCHAR(10) NOT NULL CHECK (metric IN ('ACTIVITY', 'POINTS')),
    recent_daily    DOUBLE PRECISION NOT NULL,
    baseline_daily  DOUBLE PRECISION NOT NULL,
    drop_rate       DOUBLE PRECISION NOT NULL,
    PRIMARY KEY (alert_date, employee_id)
);

CREATE TABLE IF NOT EXISTS action_playbook (
    id                  BIGSERIAL PRIMARY KEY,
    segment_label       VARCHAR(20) NOT NULL,
    alert_status        VARCHAR(10) NOT NULL CHECK (alert_status IN ('NO_ALERT', 'ALERT')),
    recommendation_text VARCHAR(1000) NOT NULL,
    UNIQUE (segment_label, alert_status)
);

-- 曝光：用户在某个频道入口的信息流里"看到"一条内容；点击的曝光对应一条 pv_log。
CREATE TABLE IF NOT EXISTS impression (
    id                  BIGSERIAL PRIMARY KEY,
    viewer_employee_id  BIGINT NOT NULL REFERENCES employee(id),
    content_id          BIGINT NOT NULL REFERENCES content(id),
    entry_channel_id    BIGINT NOT NULL REFERENCES channel(id),
    impression_time     TIMESTAMP NOT NULL,
    clicked             BOOLEAN NOT NULL,
    simulation_batch_id VARCHAR(64)
);

-- 关注关系：员工关注某个账号；unfollow_time 为空表示仍在关注。只记录，不计分。
CREATE TABLE IF NOT EXISTS follow_relation (
    id                   BIGSERIAL PRIMARY KEY,
    follower_employee_id BIGINT NOT NULL REFERENCES employee(id),
    account_id           BIGINT NOT NULL REFERENCES account(id),
    follow_time          TIMESTAMP NOT NULL,
    unfollow_time        TIMESTAMP,
    simulation_batch_id  VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS search_log (
    id                  BIGSERIAL PRIMARY KEY,
    employee_id         BIGINT NOT NULL REFERENCES employee(id),
    keyword             VARCHAR(100) NOT NULL,
    search_time         TIMESTAMP NOT NULL,
    clicked_content_id  BIGINT REFERENCES content(id),
    simulation_batch_id VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS content_tag (
    id                  BIGSERIAL PRIMARY KEY,
    content_id          BIGINT NOT NULL REFERENCES content(id),
    tag                 VARCHAR(50) NOT NULL,
    simulation_batch_id VARCHAR(64),
    UNIQUE (content_id, tag)
);

CREATE INDEX IF NOT EXISTS idx_impression_entry_time ON impression(entry_channel_id, impression_time);
CREATE INDEX IF NOT EXISTS idx_impression_content ON impression(content_id);
CREATE INDEX IF NOT EXISTS idx_follow_account ON follow_relation(account_id);
CREATE INDEX IF NOT EXISTS idx_follow_follower ON follow_relation(follower_employee_id);
CREATE INDEX IF NOT EXISTS idx_search_log_time ON search_log(search_time);
CREATE INDEX IF NOT EXISTS idx_content_tag_content ON content_tag(content_id);
CREATE INDEX IF NOT EXISTS idx_content_tag_tag ON content_tag(tag);

-- 增长闭环：告警（同一对象同一统计日的同类告警只有一条）和运营任务。
-- 不设外键：它们指向的模拟对象会被历史回填整体重建，回填时一并清空。
CREATE TABLE IF NOT EXISTS growth_alert (
    id          BIGSERIAL PRIMARY KEY,
    kind        VARCHAR(60) NOT NULL,
    severity    VARCHAR(10) NOT NULL CHECK (severity IN ('CRITICAL', 'WARN')),
    entity_type VARCHAR(20) NOT NULL,
    entity_id   BIGINT,
    entity_name VARCHAR(100) NOT NULL,
    period_end  DATE NOT NULL,
    message     VARCHAR(500) NOT NULL,
    status      VARCHAR(10) NOT NULL CHECK (status IN ('OPEN', 'ACKED', 'CLOSED')),
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP NOT NULL,
    UNIQUE (kind, entity_type, entity_name, period_end)
);

CREATE TABLE IF NOT EXISTS growth_task (
    id             BIGSERIAL PRIMARY KEY,
    title          VARCHAR(200) NOT NULL,
    task_type      VARCHAR(30) NOT NULL,
    entity_type    VARCHAR(20) NOT NULL,
    entity_id      BIGINT,
    entity_name    VARCHAR(100),
    metric         VARCHAR(30) NOT NULL,
    baseline_value DOUBLE PRECISION,
    target_value   DOUBLE PRECISION NOT NULL,
    owner_name     VARCHAR(50),
    start_date     DATE NOT NULL,
    due_date       DATE,
    status         VARCHAR(12) NOT NULL CHECK (status IN ('TODO', 'DOING', 'DONE', 'CANCELLED')),
    note           VARCHAR(500),
    alert_id       BIGINT,
    created_at     TIMESTAMP NOT NULL,
    updated_at     TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_growth_alert_status ON growth_alert(status, severity);
CREATE INDEX IF NOT EXISTS idx_growth_task_status ON growth_task(status);

-- 管理者看板配置。责任映射为当前配置，频道重建时自动删除旧关联。
CREATE TABLE IF NOT EXISTS management_channel_owner (
    channel_id BIGINT PRIMARY KEY REFERENCES channel(id) ON DELETE CASCADE,
    department VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS management_target (
    scope_type VARCHAR(20) NOT NULL,
    scope_id BIGINT NOT NULL,
    period VARCHAR(12) NOT NULL,
    period_start DATE NOT NULL,
    metric VARCHAR(20) NOT NULL,
    target_value DOUBLE PRECISION NOT NULL CHECK (target_value > 0),
    PRIMARY KEY (scope_type, scope_id, period, period_start, metric)
);
CREATE TABLE IF NOT EXISTS growth_task_review (
    task_id BIGINT NOT NULL REFERENCES growth_task(id) ON DELETE CASCADE,
    completion_version TIMESTAMP NOT NULL,
    summary VARCHAR(2000) NOT NULL,
    baseline_value DOUBLE PRECISION,
    current_value DOUBLE PRECISION,
    target_value DOUBLE PRECISION NOT NULL,
    reviewed_at TIMESTAMP NOT NULL,
    PRIMARY KEY (task_id, completion_version)
);

CREATE TABLE IF NOT EXISTS community_member (
    subject VARCHAR(512) PRIMARY KEY,
    employee_id BIGINT NOT NULL UNIQUE REFERENCES employee(id) ON DELETE CASCADE,
    account_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    role VARCHAR(16) NOT NULL CHECK (role IN ('MEMBER','OPERATOR','ADMIN'))
);

CREATE TABLE IF NOT EXISTS community_story (
    content_id BIGINT PRIMARY KEY REFERENCES content(id) ON DELETE CASCADE,
    title VARCHAR(160) NOT NULL,
    body TEXT NOT NULL,
    cover_url VARCHAR(1000),
    media_url VARCHAR(1000),
    duration_seconds INTEGER,
    featured_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS community_story_image (
    content_id BIGINT NOT NULL REFERENCES community_story(content_id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position >= 0),
    image_url VARCHAR(1000) NOT NULL,
    PRIMARY KEY (content_id, position)
);

CREATE TABLE IF NOT EXISTS community_demo_hot_snapshot (
    sample_key VARCHAR(80) PRIMARY KEY,
    as_of TIMESTAMP NOT NULL,
    pinned_id BIGINT REFERENCES community_story(content_id) ON DELETE SET NULL
);
CREATE TABLE IF NOT EXISTS community_demo_hot_story (
    sample_key VARCHAR(80) NOT NULL REFERENCES community_demo_hot_snapshot(sample_key) ON DELETE CASCADE,
    content_id BIGINT NOT NULL REFERENCES community_story(content_id) ON DELETE CASCADE,
    participants INTEGER NOT NULL CHECK (participants > 0),
    PRIMARY KEY (sample_key, content_id)
);

CREATE TABLE IF NOT EXISTS community_draft (
    draft_id VARCHAR(36) PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    channel_id BIGINT NOT NULL REFERENCES channel(id),
    kind VARCHAR(10) NOT NULL CHECK (kind IN ('ARTICLE','VIDEO')),
    title VARCHAR(160) NOT NULL,
    body TEXT NOT NULL,
    cover_url VARCHAR(1000),
    media_url VARCHAR(1000),
    duration_seconds INTEGER,
    tags VARCHAR(400),
    published_content_id BIGINT UNIQUE REFERENCES content(id) ON DELETE CASCADE,
    updated_at TIMESTAMP NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_community_draft_owner ON community_draft(owner_id, updated_at);

CREATE TABLE IF NOT EXISTS community_reaction (
    employee_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    content_id BIGINT NOT NULL REFERENCES community_story(content_id) ON DELETE CASCADE,
    kind VARCHAR(10) NOT NULL CHECK (kind IN ('LIKE','FAVORITE')),
    active BOOLEAN NOT NULL,
    revision INTEGER NOT NULL,
    changed_at TIMESTAMP NOT NULL,
    PRIMARY KEY (employee_id,content_id,kind)
);

CREATE TABLE IF NOT EXISTS community_comment_body (
    comment_id BIGINT PRIMARY KEY REFERENCES comment(id) ON DELETE CASCADE,
    employee_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    operation_key VARCHAR(80) NOT NULL,
    body VARCHAR(2000) NOT NULL,
    UNIQUE (employee_id,operation_key)
);

CREATE TABLE IF NOT EXISTS community_live (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    host VARCHAR(100) NOT NULL,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    replay_content_id BIGINT REFERENCES community_story(content_id) ON DELETE SET NULL,
    stable_key VARCHAR(80) UNIQUE,
    CHECK (starts_at < ends_at)
);
CREATE TABLE IF NOT EXISTS community_reservation (
    live_id BIGINT NOT NULL REFERENCES community_live(id) ON DELETE CASCADE,
    employee_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    PRIMARY KEY (live_id,employee_id)
);

CREATE TABLE IF NOT EXISTS community_outbox (
    id BIGSERIAL PRIMARY KEY,
    event_key VARCHAR(160) NOT NULL UNIQUE,
    member_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    event_type VARCHAR(30) NOT NULL,
    content_id BIGINT REFERENCES content(id) ON DELETE CASCADE,
    reference_id BIGINT,
    occurred_at TIMESTAMP NOT NULL,
    payload TEXT,
    processed BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_community_outbox_pending ON community_outbox(processed,id);

CREATE TABLE IF NOT EXISTS community_seed (
    seed_key VARCHAR(80) PRIMARY KEY,
    complete BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS community_visit (
    id VARCHAR(36) PRIMARY KEY,
    member_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    source VARCHAR(24) NOT NULL,
    started_at TIMESTAMP NOT NULL,
    touched_at TIMESTAMP NOT NULL,
    last_step INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_community_visit_start ON community_visit(started_at,id);
CREATE INDEX IF NOT EXISTS idx_community_visit_member_start ON community_visit(member_id,started_at);

CREATE TABLE IF NOT EXISTS community_visit_step (
    visit_id VARCHAR(36) NOT NULL REFERENCES community_visit(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    label_key VARCHAR(32) NOT NULL,
    PRIMARY KEY (visit_id,position)
);

CREATE TABLE IF NOT EXISTS community_impression_key (
    visit_id VARCHAR(36) NOT NULL REFERENCES community_visit(id) ON DELETE CASCADE,
    exposure_key VARCHAR(36) NOT NULL,
    impression_id BIGINT NOT NULL REFERENCES impression(id) ON DELETE CASCADE,
    PRIMARY KEY (visit_id,exposure_key)
);

CREATE TABLE IF NOT EXISTS community_view_key (
    member_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    view_key VARCHAR(36) NOT NULL,
    pv_id BIGINT NOT NULL REFERENCES pv_log(id) ON DELETE CASCADE,
    PRIMARY KEY (member_id,view_key)
);

CREATE TABLE IF NOT EXISTS community_search_key (
    visit_id VARCHAR(36) NOT NULL REFERENCES community_visit(id) ON DELETE CASCADE,
    search_key VARCHAR(36) NOT NULL,
    search_id BIGINT NOT NULL REFERENCES search_log(id) ON DELETE CASCADE,
    PRIMARY KEY (visit_id,search_key)
);

CREATE TABLE IF NOT EXISTS community_visit_event (
    event_key VARCHAR(160) PRIMARY KEY REFERENCES community_outbox(event_key) ON DELETE CASCADE,
    visit_id VARCHAR(36) NOT NULL REFERENCES community_visit(id) ON DELETE CASCADE,
    sequence_no INTEGER NOT NULL,
    reported_at TIMESTAMP,
    UNIQUE (visit_id,sequence_no)
);
CREATE INDEX IF NOT EXISTS idx_community_exposure_key ON community_impression_key(exposure_key);
CREATE INDEX IF NOT EXISTS idx_community_search_key ON community_search_key(search_key);

CREATE TABLE IF NOT EXISTS simulation_step_destination (
    visit_id VARCHAR(36) NOT NULL,
    position INTEGER NOT NULL,
    channel_id BIGINT REFERENCES channel(id),
    content_id BIGINT REFERENCES content(id),
    PRIMARY KEY (visit_id, position),
    FOREIGN KEY (visit_id, position) REFERENCES community_visit_step(visit_id, position) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_community_outbox_actor_pending ON community_outbox(member_id,processed,id);

CREATE TABLE IF NOT EXISTS simulation_discussion (
    question_id BIGINT PRIMARY KEY REFERENCES comment(id),
    reply_id BIGINT REFERENCES comment(id),
    return_visit_id VARCHAR(36) REFERENCES community_visit(id)
);

CREATE TABLE IF NOT EXISTS simulation_run (
    id VARCHAR(36) PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES employee(id),
    request_key VARCHAR(36) NOT NULL,
    config_json TEXT NOT NULL,
    status VARCHAR(16) NOT NULL,
    stage VARCHAR(24) NOT NULL,
    progress INTEGER NOT NULL DEFAULT 0,
    cancel_requested BOOLEAN NOT NULL DEFAULT FALSE,
    summary_json TEXT,
    failure_message VARCHAR(200),
    created_at TIMESTAMP NOT NULL,
    UNIQUE (owner_id,request_key)
);
CREATE INDEX IF NOT EXISTS idx_simulation_run_status_time ON simulation_run(status,created_at);

CREATE TABLE IF NOT EXISTS simulation_template (
    id VARCHAR(36) PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES employee(id),
    name VARCHAR(80) NOT NULL,
    config_json TEXT NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS simulation_dispatch (
    id INTEGER PRIMARY KEY,
    marker BOOLEAN NOT NULL DEFAULT TRUE
);
