package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityViewer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/community")
public class CommunityInteractionController {
    private final CommunityViewer viewers;
    private final CommunityInteractionService interactions;

    public CommunityInteractionController(CommunityViewer viewers, CommunityInteractionService interactions) {
        this.viewers = viewers;
        this.interactions = interactions;
    }
    public record Reaction(CommunityInteractionService.ReactionKind kind, boolean active) {}
    public record Active(boolean active) {}
    public record Share(String operationKey) {}

    @GetMapping("/contents/{id}/interaction")
    public CommunityInteractionService.State state(HttpServletRequest request, @PathVariable long id) {
        return interactions.state(viewers.member(request), id);
    }

    @PutMapping("/contents/{id}/reaction")
    public CommunityInteractionService.State react(HttpServletRequest request, @PathVariable long id, @RequestBody Reaction body,
        @RequestHeader(value="X-Community-Visit",required=false) String visit) {
        if (body.kind == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
        return interactions.react(viewers.member(request), id, body.kind, body.active, visit);
    }

    @GetMapping("/contents/{id}/comments")
    public List<CommunityInteractionService.CommentItem> comments(HttpServletRequest request, @PathVariable long id) {
        viewers.member(request);
        return interactions.list(id);
    }

    @PostMapping("/contents/{id}/comments")
    public CommunityInteractionService.CommentItem comment(HttpServletRequest request, @PathVariable long id,
        @RequestBody CommunityInteractionService.CommentInput body, @RequestHeader(value="X-Community-Visit",required=false) String visit) {
        return interactions.comment(viewers.member(request), id, body, visit);
    }

    @PutMapping("/accounts/{id}/follow")
    public Map<String, Boolean> follow(HttpServletRequest request, @PathVariable long id, @RequestBody Active body,
        @RequestHeader(value="X-Community-Visit",required=false) String visit) {
        return Map.of("active", interactions.follow(viewers.member(request), id, body.active, visit));
    }

    @GetMapping("/me/following")
    public List<CommunityInteractionService.Followed> following(HttpServletRequest request) {
        return interactions.following(viewers.member(request));
    }

    @PostMapping("/contents/{id}/share")
    public void share(HttpServletRequest request, @PathVariable long id, @RequestBody Share body,
                      @RequestHeader(value="X-Community-Visit",required=false) String visit) {
        interactions.share(viewers.member(request), id, body.operationKey, visit);
    }
}
