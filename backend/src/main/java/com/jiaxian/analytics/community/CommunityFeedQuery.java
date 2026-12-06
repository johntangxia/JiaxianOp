package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import static org.springframework.http.HttpStatus.*;

@Service
public class CommunityFeedQuery {
    public record Post(long id, long accountId, String author, String channelKey, String channelLabel,
                       String type, String title, String body, String coverUrl, String mediaUrl,
                       Integer durationSeconds, LocalDateTime publishedAt, int featuredOrder, long replies,
                       List<String> imageUrls) {
        Post withImages(List<String> images) {
            return new Post(id, accountId, author, channelKey, channelLabel, type, title, body, coverUrl,
                mediaUrl, durationSeconds, publishedAt, featuredOrder, replies, List.copyOf(images));
        }
    }
    public record Page(List<Post> items, String nextCursor) {}
    record Cursor(int rank, LocalDateTime time, long id) {
        String encode() {
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                (rank + "|" + time + "|" + id).getBytes(StandardCharsets.UTF_8));
        }
        static Cursor decode(String input) {
            try {
                String[] parts = new String(Base64.getUrlDecoder().decode(input), StandardCharsets.UTF_8).split("\\|", -1);
                if (parts.length != 3) throw new IllegalArgumentException();
                return new Cursor(Integer.parseInt(parts[0]), LocalDateTime.parse(parts[1]), Long.parseLong(parts[2]));
            } catch (RuntimeException e) {
                throw new ResponseStatusException(BAD_REQUEST, "无效分页游标");
            }
        }
    }

    private static final String SELECT = """
        SELECT c.id,c.account_id,a.name,c.channel_id,c.type,s.title,s.body,s.cover_url,s.media_url,s.duration_seconds,
          c.publish_time,s.featured_order,(SELECT COUNT(*) FROM comment cb WHERE cb.content_id=c.id) AS replies
        FROM community_story s JOIN content c ON c.id=s.content_id JOIN account a ON a.id=c.account_id WHERE 1=1
        """;
    private record StoryImage(long contentId, String url) {}
    private final JdbcTemplate jdbc;
    private final ChannelCatalog catalog;

    public CommunityFeedQuery(JdbcTemplate jdbc, ChannelCatalog catalog) { this.jdbc = jdbc; this.catalog = catalog; }

    public Page feed(Member member, String key, String cursor) {
        var channel = catalog.require(key);
        if (channel.type().equals("DOMAIN")) return page(" AND c.channel_id=?", List.of(channel.id()), false, cursor);
        return switch (key) {
            case "following" -> page("""
                AND EXISTS(SELECT 1 FROM follow_relation f WHERE f.account_id=c.account_id
                AND f.follower_employee_id=? AND f.unfollow_time IS NULL)
                """, List.of(member.memberId()), false, cursor);
            case "video" -> page(" AND c.type='VIDEO'", List.of(), false, cursor);
            case "recommended" -> page("", List.of(), true, cursor);
            default -> new Page(List.of(), null);
        };
    }

    public Page search(String input, String cursor) {
        String value = CommunityContentService.text(input, 100);
        if (value.isBlank()) return new Page(List.of(), null);
        String pattern = "%" + value.toLowerCase(java.util.Locale.ROOT).replace("!", "!!")
            .replace("%", "!%").replace("_", "!_") + "%";
        return page("""
            AND (lower(s.title) LIKE ? ESCAPE '!' OR lower(s.body) LIKE ? ESCAPE '!'
              OR EXISTS(SELECT 1 FROM content_tag t WHERE t.content_id=c.id AND lower(t.tag) LIKE ? ESCAPE '!'))
            """, List.of(pattern, pattern, pattern), false, cursor);
    }

    public Post detail(long id) {
        return query(" AND c.id=?", List.of(id), "").stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "内容不存在"));
    }

    public Page personal(Member member, String type, String cursor) {
        return switch (type) {
            case "saved" -> page("""
                AND EXISTS(SELECT 1 FROM community_reaction r WHERE r.content_id=c.id
                AND r.employee_id=? AND r.kind='FAVORITE' AND r.active=TRUE)
                """, List.of(member.memberId()), false, cursor);
            case "posts" -> page(" AND c.account_id=?", List.of(member.accountId()), false, cursor);
            default -> throw new ResponseStatusException(NOT_FOUND);
        };
    }

    private Page page(String filter, List<Object> args, boolean featured, String token) {
        var parameters = new ArrayList<>(args);
        String rank = featured ? "s.featured_order," : "";
        if (token != null && !token.isBlank()) {
            if (token.length() > 180) throw new ResponseStatusException(BAD_REQUEST, "无效分页游标");
            Cursor cursor = Cursor.decode(token);
            filter += featured ? " AND (s.featured_order,c.publish_time,c.id)<(?,?,?)" : " AND (c.publish_time,c.id)<(?,?)";
            if (featured) parameters.add(cursor.rank());
            parameters.add(cursor.time());
            parameters.add(cursor.id());
        }
        var items = query(filter, parameters, " ORDER BY " + (featured ? "s.featured_order DESC," : "") + "c.publish_time DESC,c.id DESC LIMIT 21");
        if (items.size() <= 20) return new Page(items, null);
        Post last = items.get(19);
        return new Page(items.subList(0, 20), new Cursor(rank.isEmpty() ? 0 : last.featuredOrder(), last.publishedAt(), last.id()).encode());
    }

    private List<Post> query(String filter, List<Object> args, String order) {
        Map<Long, ChannelCatalog.Item> channels = catalog.list().stream().collect(Collectors.toMap(ChannelCatalog.Item::id, Function.identity()));
        List<Post> posts = jdbc.query(SELECT + filter + order,
            (rs, n) -> post(rs, channels.get(rs.getLong("channel_id"))), args.toArray());
        if (posts.isEmpty()) return posts;
        String placeholders = String.join(",", java.util.Collections.nCopies(posts.size(), "?"));
        Map<Long, List<String>> images = jdbc.query(
            "SELECT content_id,image_url FROM community_story_image WHERE content_id IN (" + placeholders + ") ORDER BY position",
            (rs, n) -> new StoryImage(rs.getLong(1), rs.getString(2)), posts.stream().map(Post::id).toArray())
            .stream().collect(Collectors.groupingBy(StoryImage::contentId,
                Collectors.mapping(StoryImage::url, Collectors.toList())));
        return posts.stream().map(post -> images.containsKey(post.id()) ? post.withImages(images.get(post.id())) : post).toList();
    }

    private Post post(ResultSet rs, ChannelCatalog.Item channel) throws SQLException {
        String cover = rs.getString("cover_url");
        return new Post(rs.getLong("id"), rs.getLong("account_id"), rs.getString("name"),
            channel == null ? "" : channel.key(), channel == null ? "" : channel.label(),
            rs.getString("type"), rs.getString("title"), rs.getString("body"), rs.getString("cover_url"), rs.getString("media_url"),
            rs.getObject("duration_seconds", Integer.class), rs.getTimestamp("publish_time").toLocalDateTime(),
            rs.getInt("featured_order"), rs.getLong("replies"), cover == null || cover.isBlank() ? List.of() : List.of(cover));
    }
}
