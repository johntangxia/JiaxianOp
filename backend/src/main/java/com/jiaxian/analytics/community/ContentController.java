package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityViewer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/community")
public class ContentController {
    private final CommunityViewer viewers;
    private final CommunityContentService contents;
    private final CommunityFeedQuery feed;

    public ContentController(CommunityViewer viewers, CommunityContentService contents, CommunityFeedQuery feed) {
        this.viewers = viewers;
        this.contents = contents;
        this.feed = feed;
    }

    @GetMapping("/feed")
    public CommunityFeedQuery.Page feed(HttpServletRequest request, @RequestParam(defaultValue="recommended") String channel,
                                       @RequestParam(required=false) String cursor) {
        return feed.feed(viewers.member(request), channel, cursor);
    }
    @GetMapping("/search")
    public CommunityFeedQuery.Page search(HttpServletRequest request, @RequestParam String q, @RequestParam(required=false) String cursor) {
        viewers.member(request);
        return feed.search(q, cursor);
    }
    @GetMapping("/contents/{id}")
    public CommunityFeedQuery.Post detail(HttpServletRequest request, @PathVariable long id) {
        viewers.member(request);
        return feed.detail(id);
    }
    @GetMapping("/me/drafts")
    public Object drafts(HttpServletRequest request) { return contents.drafts(viewers.member(request)); }
    @GetMapping("/me/{type:saved|posts}")
    public CommunityFeedQuery.Page personal(HttpServletRequest request, @PathVariable String type, @RequestParam(required=false) String cursor) {
        return feed.personal(viewers.member(request), type, cursor);
    }
    @GetMapping("/drafts/{id}")
    public CommunityContentService.Draft draft(HttpServletRequest request, @PathVariable String id) {
        return contents.draft(viewers.member(request), id);
    }
    @PostMapping("/drafts")
    public CommunityContentService.Draft create(HttpServletRequest request, @RequestBody CommunityContentService.DraftInput input) {
        return contents.create(viewers.member(request), input);
    }
    @PatchMapping("/drafts/{id}")
    public CommunityContentService.Draft edit(HttpServletRequest request, @PathVariable String id, @RequestBody CommunityContentService.DraftInput input) {
        return contents.update(viewers.member(request), id, input);
    }
    @PostMapping("/drafts/{id}/publish")
    public CommunityContentService.Published publish(HttpServletRequest request, @PathVariable String id,
        @RequestHeader(value="X-Community-Visit",required=false) String visit) {
        return contents.publish(viewers.member(request), id, visit);
    }
}
