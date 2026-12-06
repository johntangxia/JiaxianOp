package com.jiaxian.analytics.community.security;

import com.jiaxian.analytics.community.CommunityViewerController;
import com.jiaxian.analytics.community.CommunityDiscoveryController;
import com.jiaxian.analytics.community.CommunityDiscoveryService;
import com.jiaxian.analytics.community.events.CommunityEventController;
import com.jiaxian.analytics.community.events.CommunityTelemetry;
import com.jiaxian.analytics.community.events.CommunityVisitFlow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

@WebMvcTest({CommunityViewerController.class, CommunityEventController.class, CommunityDiscoveryController.class})
@Import({CommunitySecurityConfig.class, CommunityAccessIT.LiveConfig.class})
class CommunityAccessIT {
    private static final String ISSUER = "https://identity.example.test";
    private static final String FLOW = "/api/community/operations/visit-flow?from=2026-12-03&to=2026-12-03";
    @Autowired MockMvc mvc;
    @MockBean JdbcTemplate jdbc;
    @MockBean CommunityIdentityStore identities;
    @MockBean CommunityTelemetry events;
    @MockBean CommunityVisitFlow flow;
    @MockBean CommunityDiscoveryService discovery;

    @Test void checksLiveMembershipAtTheHttpBoundary() throws Exception {
        member("reader", "MEMBER");
        member("operator", "OPERATOR");
        var day = LocalDate.of(2026, 12, 3);
        when(flow.read(day, day, null)).thenReturn(new CommunityVisitFlow.Result(0,List.of()));
        mvc.perform(get(FLOW)).andExpect(status().isUnauthorized());
        when(discovery.board(eq("video"), any(CommunityViewer.Member.class))).thenReturn(
            new CommunityDiscoveryService.Board("video", "RECENT", day.minusDays(1).atStartOfDay(),
                day.atStartOfDay(), null, List.of()));
        mvc.perform(get("/api/community/trending/board").param("kind", "video"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/community/trending/board").param("kind", "video").session(session("reader")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.source").value("RECENT"));
        mvc.perform(get("/api/community/me").session(session("reader"))).andExpect(status().isOk())
            .andExpect(jsonPath("$.canOpenOperations").value(false));
        mvc.perform(get(FLOW).session(session("reader"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/dimensions/channels").session(session("reader"))).andExpect(status().isForbidden());
        mvc.perform(get(FLOW).session(session("operator"))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/admin/simulator/status").session(session("operator"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/community/visits").session(session("reader"))).andExpect(status().isForbidden());
    }

    @Test void loginRemembersAnAllowedLocalDestinationOnly() throws Exception {
        String destination = "/community/contents/23?source=share";
        var result = mvc.perform(get("/oauth2/authorization/community").param("returnTo", destination))
            .andExpect(status().is3xxRedirection()).andReturn();
        assertThat(result.getRequest().getSession().getAttribute("communityReturnTo")).isEqualTo(destination);
        assertThat(CommunitySecurityConfig.returnTo("//example.test")).isEqualTo("/community");
        assertThat(CommunitySecurityConfig.returnTo("/%2fexample.test")).isEqualTo("/community");
    }

    private void member(String subject, String role) {
        when(jdbc.query(contains("WHERE m.subject"), any(RowMapper.class), eq(ISSUER + "|" + subject)))
            .thenReturn(List.of(new CommunityViewer.Member(10L, subject, 20L, role, false)));
    }

    private static MockHttpSession session(String subject) {
        var now = Instant.now();
        var token = new OidcIdToken("test-id-token", now, now.plusSeconds(3600), Map.of("iss", ISSUER, "sub", subject));
        var user = new DefaultOidcUser(List.of(), token);
        var auth = UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, new SecurityContextImpl(auth));
        return session;
    }

    @TestConfiguration
    static class LiveConfig {
        @Bean CommunityViewer viewer(JdbcTemplate jdbc, CommunityIdentityStore identities) {
            return new CommunityViewer(jdbc, "live", identities);
        }
        @Bean ClientRegistrationRepository clientRegistrationRepository() {
            var provider = ClientRegistration.withRegistrationId("community").clientId("local-client")
                .clientSecret("local-fake-secret").authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}").scope("openid")
                .authorizationUri(ISSUER + "/authorize").tokenUri(ISSUER + "/token")
                .jwkSetUri(ISSUER + "/keys").userNameAttributeName("sub").build();
            return new InMemoryClientRegistrationRepository(provider);
        }
    }
}
