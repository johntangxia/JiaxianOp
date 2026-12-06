package com.jiaxian.analytics.community.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Service
public class CommunityViewer {
    public record Member(long memberId, String displayName, long accountId, String role, boolean demo) {
        public boolean operator() { return role.equals("OPERATOR") || admin(); }
        public boolean admin() { return role.equals("ADMIN"); }
        public boolean canOpenOperations() { return demo || operator(); }
    }

    private final JdbcTemplate jdbc;
    private final String mode;
    private final CommunityIdentityStore identities;

    public CommunityViewer(JdbcTemplate jdbc, @Value("${community.mode:legacy}") String mode,
                           CommunityIdentityStore identities) {
        this.jdbc = jdbc;
        this.mode = mode;
        this.identities = identities;
    }

    public boolean enabled() { return !mode.equals("legacy"); }
    public boolean demo() { return mode.equals("demo"); }

    public Member member(HttpServletRequest request) {
        Member member = resolve(request, request.getUserPrincipal());
        if (member == null) throw new ResponseStatusException(UNAUTHORIZED, "请先登录社区");
        return member;
    }

    Member resolve(HttpServletRequest request, Object principal) {
        if (!enabled()) return null;
        if (request.getAttribute("communityViewer") instanceof Member cached) return cached;
        String subject;
        if (demo()) {
            var session = request.getSession();
            synchronized (session) {
                subject = (String) session.getAttribute("communityDemoSubject");
                if (subject == null) {
                    subject = "demo:" + UUID.randomUUID();
                    identities.createDemo(subject, "林舟");
                    session.setAttribute("communityDemoSubject", subject);
                }
            }
        } else {
            if (!(principal instanceof Authentication auth) || !(auth.getPrincipal() instanceof OidcUser oidc)) {
                return null;
            }
            subject = oidc.getIssuer() + "|" + oidc.getSubject();
        }
        List<Member> members = jdbc.query("""
                SELECT m.employee_id, e.name, m.account_id, m.role
                FROM community_member m JOIN employee e ON e.id = m.employee_id
                WHERE m.subject = ?
                """, (rs, n) -> new Member(rs.getLong(1), rs.getString(2), rs.getLong(3), rs.getString(4), demo()), subject);
        Member member = members.isEmpty() ? null : members.get(0);
        if (member != null) request.setAttribute("communityViewer", member);
        return member;
    }
}
