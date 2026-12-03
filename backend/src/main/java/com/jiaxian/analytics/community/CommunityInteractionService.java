package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.events.CommunityTelemetry;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import com.jiaxian.analytics.domain.Comment;
import com.jiaxian.analytics.repository.CommentRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import static org.springframework.http.HttpStatus.*;

@Service
public class CommunityInteractionService {
    public enum ReactionKind { LIKE, FAVORITE }
    public record State(boolean liked, boolean saved, boolean following, long likes) {}
    public record CommentInput(String body, Long parentId, String operationKey) {}
    public record CommentItem(long id, long contentId, Long parentId, String author, String body, LocalDateTime createdAt) {}
    public record Followed(long id, String name) {}
    private record Reaction(boolean active, int revision) {}

    private final JdbcTemplate jdbc;
    private final CommentRepository comments;
    private final CommunityFeedQuery feed;
    private final CommunityContentService content;
    private final CommunityTelemetry telemetry;

    public CommunityInteractionService(JdbcTemplate jdbc, CommentRepository comments, CommunityFeedQuery feed,
                                       CommunityContentService content, CommunityTelemetry telemetry) {
        this.jdbc = jdbc;
        this.comments = comments;
        this.feed = feed;
        this.content = content;
        this.telemetry = telemetry;
    }

    public State state(Member member, long id) {
        var post = feed.detail(id);
        List<String> reacting = jdbc.queryForList("""
             SELECT kind FROM community_reaction WHERE employee_id=? AND content_id=? AND active=TRUE
             """, String.class, member.memberId(), id);
        long likes = jdbc.queryForObject("""
             SELECT COUNT(*) FROM community_reaction WHERE content_id=? AND kind='LIKE' AND active=TRUE
             """, Long.class, id);
        return new State(reacting.contains("LIKE"), reacting.contains("FAVORITE"),
            follows(member.memberId(), post.accountId()), likes);
    }

    @Transactional
    public State react(Member member, long contentId, ReactionKind kind, boolean active, String visitId) {
        content.requirePublished(contentId);
        lockMember(member);
        var current = jdbc.query("""
             SELECT active,revision FROM community_reaction WHERE employee_id=? AND content_id=? AND kind=?
             """, (rs, n) -> new Reaction(rs.getBoolean(1), rs.getInt(2)), member.memberId(), contentId, kind.name())
            .stream().findFirst().orElse(new Reaction(false, 0));
        if (current.active == active) return state(member, contentId);
        int revision = current.revision + 1;
        if (current.revision == 0) {
            jdbc.update("""
                INSERT INTO community_reaction(employee_id,content_id,kind,active,revision,changed_at) VALUES (?,?,?,?,?,?)
                """, member.memberId(), contentId, kind.name(), active, revision, CommunityTime.now());
        } else {
            jdbc.update("""
                UPDATE community_reaction SET active=?,revision=?,changed_at=? WHERE employee_id=? AND content_id=? AND kind=?
                """, active, revision, CommunityTime.now(), member.memberId(), contentId, kind.name());
        }
        if (active && revision == 1) {
            telemetry.interaction(member.memberId(), visitId, "reaction:" + member.memberId() + ":" + contentId + ":" + kind,
                kind.name(), contentId, null, kind.name().toLowerCase(java.util.Locale.ROOT));
        } else if (active) {
            telemetry.interaction(member.memberId(), visitId, "reactivated:" + member.memberId() + ":" + contentId + ":" + kind + ":" + revision,
                "REACTIVATED", contentId, null, kind.name().toLowerCase(java.util.Locale.ROOT));
        }
        return state(member, contentId);
    }

    @Transactional
    public boolean follow(Member member, long account, boolean active) {
        return follow(member, account, active, null);
    }

    @Transactional
    public boolean follow(Member member, long account, boolean active, String visitId) {
        if (account == member.accountId()) throw new ResponseStatusException(BAD_REQUEST, "无需关注自己的账号");
        if (jdbc.queryForList("SELECT id FROM account WHERE id=?", Long.class, account).isEmpty()) {
            throw new ResponseStatusException(NOT_FOUND, "账号不存在");
        }
        lockMember(member);
        boolean existing = follows(member.memberId(), account);
        if (existing == active) return active;
        if (active) jdbc.update("""
            INSERT INTO follow_relation(follower_employee_id,account_id,follow_time) VALUES (?,?,?)
            """, member.memberId(), account, CommunityTime.now());
        else jdbc.update("""
            UPDATE follow_relation SET unfollow_time=? WHERE follower_employee_id=? AND account_id=? AND unfollow_time IS NULL
            """, CommunityTime.now(), member.memberId(), account);
        telemetry.interaction(member.memberId(), visitId, "follow:" + java.util.UUID.randomUUID(), "RELATION", null, account,
            active ? "followAccount" : "unfollowAccount");
        return active;
    }

    public List<Followed> following(Member member) {
        return jdbc.query("""
            SELECT a.id,a.name FROM account a WHERE EXISTS(
                SELECT 1 FROM follow_relation f WHERE f.account_id=a.id AND f.follower_employee_id=?
                AND f.unfollow_time IS NULL) ORDER BY a.id DESC LIMIT 100
            """, (rs, n) -> new Followed(rs.getLong(1), rs.getString(2)), member.memberId());
    }

    private boolean follows(long member, long account) {
        return !jdbc.queryForList("""
            SELECT id FROM follow_relation WHERE follower_employee_id=? AND account_id=? AND unfollow_time IS NULL LIMIT 1
            """, Long.class, member, account).isEmpty();
    }

    private static final String COMMENTS = """
        SELECT c.id,c.content_id,c.parent_comment_id,e.name,b.body,c.create_time FROM comment c
        JOIN community_comment_body b ON b.comment_id=c.id JOIN employee e ON e.id=c.employee_id
        """;
    private CommentItem item(ResultSet rs, int row) throws SQLException {
        return new CommentItem(rs.getLong(1), rs.getLong(2), rs.getObject(3, Long.class), rs.getString(4),
            rs.getString(5), rs.getTimestamp(6).toLocalDateTime());
    }

    public List<CommentItem> list(long id) {
        content.requirePublished(id);
        return jdbc.query(COMMENTS + " WHERE c.content_id=? ORDER BY c.create_time DESC,c.id DESC LIMIT 100", this::item, id);
    }

    @Transactional
    public CommentItem comment(Member member, long id, CommentInput input, String visitId) {
        content.requirePublished(id);
        String body = CommunityContentService.text(input.body, 2000);
        if (body.isBlank() || input.operationKey == null || !input.operationKey.matches("[a-zA-Z0-9_-]{8,80}")) {
            throw new ResponseStatusException(BAD_REQUEST, "评论与操作编号必填");
        }
        lockMember(member);
        var duplicate = jdbc.query(COMMENTS + " WHERE b.employee_id=? AND b.operation_key=?",
            this::item, member.memberId(), input.operationKey).stream().findFirst();
        if (duplicate.isPresent()) {
            CommentItem existing = duplicate.get();
            if (existing.contentId != id || !Objects.equals(existing.parentId, input.parentId) || !existing.body.equals(body)) {
                throw new ResponseStatusException(CONFLICT, "操作编号已使用");
            }
            return existing;
        }
        if (input.parentId != null && jdbc.queryForList(
            "SELECT id FROM comment WHERE id=? AND content_id=?", Long.class, input.parentId, id).isEmpty()) {
            throw new ResponseStatusException(BAD_REQUEST, "只能回复本内容的评论");
        }
        var now = CommunityTime.now();
        long comment = comments.save(Comment.builder().contentId(id).employeeId(member.memberId())
            .parentCommentId(input.parentId).createTime(now).build()).getId();
        jdbc.update("INSERT INTO community_comment_body(comment_id,employee_id,operation_key,body) VALUES (?,?,?,?)",
            comment, member.memberId(), input.operationKey, body);
        telemetry.interaction(member.memberId(), visitId, "comment:" + comment, "COMMENT", id, comment, "comment");
        return new CommentItem(comment, id, input.parentId, member.displayName(), body, now);
    }

    @Transactional
    public void share(Member member, long id, String operation, String visitId) {
        content.requirePublished(id);
        if (operation == null || !operation.matches("[a-zA-Z0-9_-]{8,80}")) throw new ResponseStatusException(BAD_REQUEST);
        lockMember(member);
        telemetry.interaction(member.memberId(), visitId, "share:" + member.memberId() + ":" + operation, "SHARE", id, null, "share");
    }

    private void lockMember(Member member) {
        jdbc.queryForObject("SELECT employee_id FROM community_member WHERE employee_id=? FOR UPDATE", Long.class, member.memberId());
    }
}
