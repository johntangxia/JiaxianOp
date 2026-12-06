package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityViewer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/community")
public class CommunityDiscoveryController {
    private final CommunityViewer viewers;
    private final CommunityDiscoveryService discovery;
    public CommunityDiscoveryController(CommunityViewer viewers, CommunityDiscoveryService discovery) {
        this.viewers = viewers;
        this.discovery = discovery;
    }
    public record Reservation(boolean active) {}

    @GetMapping("/trending")
    public List<CommunityDiscoveryService.Hot> trending(HttpServletRequest request) {
        viewers.member(request);
        return discovery.trending();
    }
    @GetMapping("/trending/board")
    public CommunityDiscoveryService.Board board(HttpServletRequest request, @RequestParam(defaultValue="all") String kind) {
        return discovery.board(kind, viewers.member(request));
    }
    @GetMapping("/live")
    public List<CommunityDiscoveryService.Live> live(HttpServletRequest request) {
        return discovery.live(viewers.member(request));
    }
    @PutMapping("/live/{id}/reservation")
    public Map<String, Boolean> reserve(HttpServletRequest request, @PathVariable long id, @RequestBody Reservation body,
        @RequestHeader(value="X-Community-Visit",required=false) String visit) {
        return Map.of("active", discovery.reserve(viewers.member(request), id, body.active, visit));
    }
}
