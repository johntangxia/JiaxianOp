package com.jiaxian.analytics.community.security;

import com.jiaxian.analytics.community.simulation.SimulationAccess;
import com.jiaxian.analytics.community.simulation.SimulationBatchFilter;
import com.jiaxian.analytics.community.simulation.SimulationRunStore;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class CommunitySecurityConfig {
    @Bean
    SecurityFilterChain communitySecurity(HttpSecurity http, CommunityViewer viewers,
                                          ObjectProvider<ClientRegistrationRepository> registrations,
                                          ObjectProvider<SimulationAccess> simulationAccess,
                                          ObjectProvider<SimulationRunStore> simulationRuns) throws Exception {
        if (!viewers.enabled()) {
            return http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll()).build();
        }
        http.csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, e) -> response.sendError(viewers.demo() ? 403 : 401)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/health").permitAll()
                .requestMatchers("/api/**").access((authentication, context) -> {
                    var request = context.getRequest();
                    var permission = CommunityPolicy.permission(request.getMethod(), request.getRequestURI().substring(request.getContextPath().length()));
                    if (permission == CommunityPolicy.Access.DISABLED) return new AuthorizationDecision(false);
                    var member = viewers.resolve(request, authentication.get());
                    var simulations = simulationAccess.getIfAvailable();
                    return new AuthorizationDecision(member != null && switch (permission) {
                        case MEMBER -> true;
                        case OPERATIONS -> member.canOpenOperations();
                        case OPERATOR -> member.operator();
                        case SIMULATION_READER -> simulations != null && simulations.available(member);
                        case SIMULATION_OPERATOR -> simulations != null && simulations.canOperate(request, member);
                        case ADMIN -> member.admin();
                        case DISABLED -> false;
                    });
                })
                .anyRequest().permitAll());
        var simulation = simulationAccess.getIfAvailable();
        if (viewers.demo() && simulation != null && simulation.enabled() && simulationRuns.getIfAvailable() != null) {
            http.addFilterAfter(new SimulationBatchFilter(simulationRuns.getObject()), AuthorizationFilter.class);
        }
        if (!viewers.demo()) {
            var resolver = new DefaultOAuth2AuthorizationRequestResolver(registrations.getObject(), "/oauth2/authorization");
            http.oauth2Login(login -> login
                .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(new OAuth2AuthorizationRequestResolver() {
                    @Override public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
                        return remember(request, resolver.resolve(request));
                    }
                    @Override public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String id) {
                        return remember(request, resolver.resolve(request, id));
                    }
                }))
                .successHandler((request, response, authentication) -> {
                    var session = request.getSession(false);
                    Object target = session == null ? null : session.getAttribute("communityReturnTo");
                    if (session != null) session.removeAttribute("communityReturnTo");
                    response.sendRedirect(target instanceof String value ? value : "/community");
                }));
        }
        return http.build();
    }

    private static OAuth2AuthorizationRequest remember(HttpServletRequest request, OAuth2AuthorizationRequest authorization) {
        if (authorization != null) request.getSession().setAttribute("communityReturnTo", returnTo(request.getParameter("returnTo")));
        return authorization;
    }

    static String returnTo(String input) {
        if (input == null || input.length() > 4096 || !input.startsWith("/") || input.startsWith("//")) return "/community";
        try {
            URI url = URI.create(input);
            String path = url.getPath();
            if (!url.isAbsolute() && url.getAuthority() == null && !path.startsWith("//")
                && path.matches("/[a-zA-Z0-9/_-]*")) return input;
        } catch (IllegalArgumentException ignored) { /* Invalid login target. */ }
        return "/community";
    }
}
