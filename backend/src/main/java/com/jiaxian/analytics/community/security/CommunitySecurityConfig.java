package com.jiaxian.analytics.community.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class CommunitySecurityConfig {
    @Bean
    SecurityFilterChain communitySecurity(HttpSecurity http, CommunityViewer viewers) throws Exception {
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
                    return new AuthorizationDecision(member != null && switch (permission) {
                        case MEMBER -> true;
                        case OPERATIONS -> member.canOpenOperations();
                        case OPERATOR -> member.operator();
                        case ADMIN -> member.admin();
                        case DISABLED -> false;
                    });
                })
                .anyRequest().permitAll());
        if (!viewers.demo()) {
            http.oauth2Login(login -> login.defaultSuccessUrl("/community", true));
        }
        return http.build();
    }
}
