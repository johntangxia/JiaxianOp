package com.jiaxian.analytics.community.events;

import com.jiaxian.analytics.community.security.CommunityViewer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/community")
public class CommunityEventController {
    public record Start(String previousVisitId, String requestId, String source, String landingUrl, String referrer) {}
    public record Session(String visitId) {}
    private final CommunityTelemetry telemetry;
    private final CommunityVisitFlow flows;
    private final CommunityViewer viewers;
    private final Map<String, String> configuredHosts;
    private static final Set<String> KNOWN_SOURCES = Set.of("welink", "w3", "app", "w3search", "voice", "public");

    public CommunityEventController(CommunityTelemetry telemetry, CommunityVisitFlow flows, CommunityViewer viewers,
        @Value("${community.source-hosts:welink.huaweicloud.com=welink}") String mappings) {
        this.telemetry = telemetry;
        this.flows = flows;
        this.viewers = viewers;
        var enabled = new java.util.HashMap<String, String>();
        Arrays.stream(mappings.split(",")).map(String::trim).filter(value -> !value.isBlank()).forEach(value -> {
            String[] parts = value.split("=", 2);
            if (parts.length != 2 || !parts[0].matches("[a-zA-Z0-9.-]+") || !KNOWN_SOURCES.contains(parts[1])) {
                throw new IllegalArgumentException("Invalid community.source-hosts mapping: " + value);
            }
            enabled.put(parts[0].toLowerCase(Locale.ROOT), parts[1]);
        });
        configuredHosts = Map.copyOf(enabled);
    }

    @PostMapping("/visits")
    public Session visit(HttpServletRequest request, @RequestBody Start input) {
        return new Session(telemetry.open(viewers.member(request), input.previousVisitId, input.requestId, source(request, input)));
    }

    @PostMapping("/events")
    public void event(HttpServletRequest request, @RequestBody CommunityTelemetry.Event input) {
        telemetry.record(viewers.member(request), input);
    }

    @GetMapping("/operations/visit-flow")
    public CommunityVisitFlow.Result flow(
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required=false) String prefix) {
        return flows.read(from, to, prefix);
    }

    private String source(HttpServletRequest request, Start input) {
        if (viewers.demo() && input.source != null) return input.source;
        String host = host(input.referrer);
        if (host.isEmpty()) {
            if (input.referrer != null && !input.referrer.isBlank()) return "pending";
            return "share".equals(input.source) ? "pending" : "direct";
        }
        if (host.equals(request.getServerName().toLowerCase(Locale.ROOT))) return "pending";
        return configuredHosts.entrySet().stream()
            .filter(entry -> host.equals(entry.getKey()) || host.endsWith("." + entry.getKey()))
            .max(java.util.Comparator.comparingInt(entry -> entry.getKey().length()))
            .map(Map.Entry::getValue).orElse("otherSite");
    }

    private static String host(String url) {
        if (url == null || url.length() > 2048) return "";
        try {
            URI uri = URI.create(url);
            return uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException ignored) { return ""; }
    }
}
