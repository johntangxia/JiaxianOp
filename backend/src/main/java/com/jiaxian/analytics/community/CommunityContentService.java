package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.events.CommunityTelemetry;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import com.jiaxian.analytics.domain.Content;
import com.jiaxian.analytics.domain.ContentAuthor;
import com.jiaxian.analytics.domain.ContentType;
import com.jiaxian.analytics.repository.ContentAuthorRepository;
import com.jiaxian.analytics.repository.ContentRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import static org.springframework.http.HttpStatus.*;

@Service
public class CommunityContentService {
    public record DraftInput(String channelKey, ContentType type, String title, String body, String coverUrl,
                             String mediaUrl, Integer durationSeconds, String tags) {}
    public record Draft(String id, String channelKey, ContentType type, String title, String body, String coverUrl,
                        String mediaUrl, Integer durationSeconds, String tags, Long publishedContentId) {}
    public record Published(long id) {}
    private record Saved(String id, long channelId, ContentType type, String title, String body, String cover,
                         String media, Integer seconds, String tags, Long published) {}

    private final JdbcTemplate jdbc;
    private final ChannelCatalog channels;
    private final ContentRepository contents;
    private final ContentAuthorRepository authors;
    private final CommunityTelemetry telemetry;

    public CommunityContentService(JdbcTemplate jdbc, ChannelCatalog channels, ContentRepository contents,
                                   ContentAuthorRepository authors, CommunityTelemetry telemetry) {
        this.jdbc = jdbc;
        this.channels = channels;
        this.contents = contents;
        this.authors = authors;
        this.telemetry = telemetry;
    }

    @Transactional
    public Draft create(Member member, DraftInput input) {
        String id = UUID.randomUUID().toString();
        Saved value = validate(id, input);
        jdbc.update("""
            INSERT INTO community_draft(draft_id,owner_id,channel_id,kind,title,body,cover_url,media_url,
              duration_seconds,tags,updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?)
            """, id, member.memberId(), value.channelId, value.type.name(), value.title, value.body, value.cover,
            value.media, value.seconds, value.tags, CommunityTime.now());
        return external(value);
    }

    @Transactional
    public Draft update(Member member, String id, DraftInput input) {
        Saved existing = requireDraft(member, id, true);
        if (existing.published != null) throw new ResponseStatusException(CONFLICT, "内容已经发布");
        Saved value = validate(id, input);
        jdbc.update("""
            UPDATE community_draft SET channel_id=?,kind=?,title=?,body=?,cover_url=?,media_url=?,
              duration_seconds=?,tags=?,updated_at=? WHERE draft_id=?
            """, value.channelId, value.type.name(), value.title, value.body, value.cover, value.media,
            value.seconds, value.tags, CommunityTime.now(), id);
        return external(value);
    }

    public Draft draft(Member member, String id) { return external(requireDraft(member, id, false)); }

    public List<Draft> drafts(Member member) {
        return jdbc.query("""
             SELECT * FROM community_draft WHERE owner_id=? AND published_content_id IS NULL
             ORDER BY updated_at DESC,draft_id DESC LIMIT 50
             """, (rs, n) -> saved(rs), member.memberId()).stream().map(this::external).toList();
    }

    @Transactional
    public Published publish(Member member, String id) {
        return publish(member, id, null);
    }

    @Transactional
    public Published publish(Member member, String id, String visitId) {
        jdbc.queryForObject("SELECT employee_id FROM community_member WHERE employee_id=? FOR UPDATE", Long.class, member.memberId());
        Saved value = requireDraft(member, id, true);
        if (value.published != null) return new Published(value.published);
        if (value.title.isBlank() || value.body.isBlank()) throw new ResponseStatusException(BAD_REQUEST, "请填写标题和正文");
        if (value.type == ContentType.VIDEO && value.media == null) {
            throw new ResponseStatusException(BAD_REQUEST, "请提供视频地址");
        }
        long content = contents.save(Content.builder().channelId(value.channelId).accountId(member.accountId())
            .type(value.type).publishTime(CommunityTime.now()).popularityWeight(1d).build()).getId();
        authors.save(ContentAuthor.builder().contentId(content).employeeId(member.memberId()).build());
        jdbc.update("""
            INSERT INTO community_story(content_id,title,body,cover_url,media_url,duration_seconds)
            VALUES (?,?,?,?,?,?)
            """, content, value.title, value.body, value.cover, value.media, value.seconds);
        for (String tag : tags(value.tags)) {
            jdbc.update("INSERT INTO content_tag(content_id,tag) VALUES (?,?)", content, tag);
        }
        jdbc.update("UPDATE community_draft SET published_content_id=? WHERE draft_id=?", content, id);
        telemetry.interaction(member.memberId(), visitId, "post:" + id, "POST", content, null, "publish");
        return new Published(content);
    }

    public void requirePublished(long id) {
        if (jdbc.queryForList("SELECT content_id FROM community_story WHERE content_id=?", Long.class, id).isEmpty()) {
            throw new ResponseStatusException(NOT_FOUND, "内容不存在");
        }
    }

    private Saved requireDraft(Member member, String id, boolean lock) {
        return jdbc.query("SELECT * FROM community_draft WHERE draft_id=? AND owner_id=?" + (lock ? " FOR UPDATE" : ""),
            (rs, n) -> saved(rs), id, member.memberId()).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "草稿不存在"));
    }

    private static Saved saved(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Saved(rs.getString("draft_id"), rs.getLong("channel_id"), ContentType.valueOf(rs.getString("kind")),
            rs.getString("title"), rs.getString("body"), rs.getString("cover_url"), rs.getString("media_url"),
            rs.getObject("duration_seconds", Integer.class), rs.getString("tags"), rs.getObject("published_content_id", Long.class));
    }

    private Draft external(Saved value) {
        String key = channels.list().stream().filter(c -> c.id() == value.channelId).findFirst()
            .map(ChannelCatalog.Item::key).orElse("");
        return new Draft(value.id, key, value.type, value.title, value.body, value.cover, value.media, value.seconds,
            value.tags, value.published);
    }

    private Saved validate(String id, DraftInput input) {
        long channel = channels.requireDomain(input.channelKey).id();
        if (input.type == null) throw new ResponseStatusException(BAD_REQUEST, "请选择内容类型");
        if (input.durationSeconds != null && (input.durationSeconds < 1 || input.durationSeconds > 86400)) {
            throw new ResponseStatusException(BAD_REQUEST, "视频时长无效");
        }
        String tags = text(input.tags, 400);
        tags(tags);
        return new Saved(id, channel, input.type, text(input.title, 160), text(input.body, 20000), media(input.coverUrl),
            input.type == ContentType.VIDEO ? media(input.mediaUrl) : null,
            input.type == ContentType.VIDEO ? input.durationSeconds : null, tags, null);
    }

    public static String text(String input, int max) {
        String value = input == null ? "" : input.trim();
        if (value.length() > max) throw new ResponseStatusException(BAD_REQUEST, "内容过长");
        return value;
    }

    static String media(String input) {
        String value = text(input, 1000);
        if (value.isEmpty()) return null;
        if (value.matches("/community-media/[a-zA-Z0-9_-]+\\.(jpg|jpeg|png|webp|mp4|webm)")) return value;
        try {
            URI uri = URI.create(value);
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null) return value;
        } catch (IllegalArgumentException e) {
            // The client receives the same error for malformed and unsupported URLs.
        }
        throw new ResponseStatusException(BAD_REQUEST, "媒体地址须使用 HTTPS");
    }

    private static List<String> tags(String value) {
        List<String> items = Arrays.stream(text(value, 600).split("[,，]")).map(String::trim).filter(t -> !t.isBlank()).distinct().toList();
        if (items.size() > 8 || items.stream().anyMatch(t -> t.length() > 32)) {
            throw new ResponseStatusException(BAD_REQUEST, "最多 8 个标签，每个不超过 32 字");
        }
        return items;
    }
}
