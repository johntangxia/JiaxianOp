package com.jiaxian.analytics.community.simulation;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

public class SimulationBatchFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Simulation-Run";
    private static final Pattern BOARDS = Pattern.compile(
        "/api/(?:meta/pv-range|dimensions/(?:channels|accounts|employees)|analytics/pv/(?:trend|top)"
        + "|channels/(?:cockpit|[0-9]+/detail)|drill/(?:channels/[0-9]+/accounts|(?:accounts|bloggers|contents)/[0-9]+)"
        + "|creators/(?:overview|ranking(?:/export)?|ladder|concentration)"
        + "|readers/(?:range|activity|retention|funnel|segments|lurkers(?:/export)?)|leaderboard/(?:month|year)(?:/periods)?"
        + "|community/operations/visit-flow(?:/destinations)?)");
    private static final Pattern RUN_ID = Pattern.compile("[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");
    private final SimulationRunStore store;

    public SimulationBatchFilter(SimulationRunStore store) { this.store = store; }

    static boolean supports(String path) { return BOARDS.matcher(path).matches(); }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String id = request.getHeader(HEADER);
        String export = path.endsWith("/export") && supports(path) ? request.getParameter("simulationRun") : null;
        if (id == null && export == null) {
            chain.doFilter(request,response);
            return;
        }
        if (id == null) id = export;
        if ((!request.getMethod().equals("GET") && !request.getMethod().equals("HEAD"))
            || !supports(path) || !RUN_ID.matcher(id).matches() || export != null && !export.equals(id)) {
            response.sendError(400,"无效的模拟批次或看板");
            return;
        }
        SimulationRunStore.Run run;
        try {
            run = store.readable(UUID.fromString(id));
        } catch (ResponseStatusException unavailable) {
            response.sendError(404,"模拟批次不存在或尚不可用");
            return;
        }
        response.setHeader("Cache-Control","no-store");
        response.addHeader("Vary",HEADER);
        try (var ignored = SimulationDataScope.beginRead(run.runId(),run.config().to())) {
            chain.doFilter(request,response);
        }
    }
}
