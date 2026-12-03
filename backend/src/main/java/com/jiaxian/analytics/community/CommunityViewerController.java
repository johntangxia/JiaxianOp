package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityViewer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommunityViewerController {
    private final CommunityViewer viewers;
    public CommunityViewerController(CommunityViewer viewers) { this.viewers = viewers; }

    public record Viewer(Long memberId, Long accountId, String displayName, boolean canOpenOperations, boolean canManageSystem, boolean demo,
                         boolean available, String csrfToken) {}

    @GetMapping("/api/community/me")
    public Viewer viewer(HttpServletRequest request) {
        if (!viewers.enabled()) return new Viewer(null, null, "", true, true, false, false, null);
        var member = viewers.member(request);
        var csrf = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        return new Viewer(member.memberId(), member.accountId(), member.displayName(), member.canOpenOperations(), member.admin(),
            member.demo(), true, csrf == null ? null : csrf.getToken());
    }
}
