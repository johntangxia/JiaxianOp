package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.ChannelCatalog;
import com.jiaxian.analytics.community.CommunityTime;
import com.jiaxian.analytics.community.security.CommunityViewer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/community/operations/simulations")
@ConditionalOnProperty(name = "community.simulations.enabled", havingValue = "true")
public class SimulationRunController {
    public record Scenario(SimulationScenario id, String label, String description, SimulationConfig defaults) {}
    public record Catalog(boolean canOperate, List<Scenario> scenarios, List<ChannelCatalog.Item> channels,
                          int maxVisits, int maxMembers, int maxContent) {}
    public record Start(UUID requestKey, SimulationConfig config) {}
    public record Restart(UUID requestKey) {}
    public record SaveTemplate(String name, SimulationConfig config) {}
    public record OperatorKey(String key) {}

    private final SimulationRunStore store;
    private final SimulationRunService jobs;
    private final CommunityViewer viewers;
    private final SimulationAccess access;
    private final ChannelCatalog channels;
    private final SimulationComparisonService comparison;

    public SimulationRunController(SimulationRunStore store, SimulationRunService jobs,
                                   CommunityViewer viewers, SimulationAccess access, ChannelCatalog channels, SimulationComparisonService comparison) {
        this.store = store;
        this.jobs = jobs;
        this.viewers = viewers;
        this.access = access;
        this.channels = channels;
        this.comparison = comparison;
    }

    @GetMapping("/scenarios")
    public Catalog scenarios(HttpServletRequest request) {
        var user = demo(request);
        var date = CommunityTime.now().toLocalDate();
        var options = Arrays.stream(SimulationScenario.values())
            .map(value -> new Scenario(value,value.label(),value.description(),SimulationConfig.defaults(value,date))).toList();
        return new Catalog(access.canOperate(request,user),options,
            channels.list().stream().filter(row -> "DOMAIN".equals(row.type())).toList(),
            SimulationConfig.MAX_VISITS, SimulationConfig.MAX_MEMBERS, SimulationConfig.MAX_CONTENT);
    }

    @PostMapping("/operator")
    public Map<String, Boolean> operator(HttpServletRequest request,@RequestBody OperatorKey input) {
        var member = demo(request);
        if (!access.canOperate(request,member) && !access.unlock(request,member,input.key)) {
            throw new ResponseStatusException(FORBIDDEN,"演示运营口令无效或尚未配置");
        }
        return Map.of("canOperate",true);
    }

    @GetMapping("/compare")
    public SimulationComparisonService.Comparison compare(HttpServletRequest request,
        @RequestParam UUID baselineRunId,@RequestParam UUID variantRunId) {
        demo(request);
        return comparison.read(baselineRunId,variantRunId);
    }

    @GetMapping("/runs")
    public List<SimulationRunStore.Run> runs(HttpServletRequest request) {
        return store.list(access.canOperate(request,demo(request)));
    }
    @GetMapping("/runs/{id}")
    public SimulationRunStore.Run run(HttpServletRequest request,@PathVariable UUID id) {
        return access.canOperate(request,demo(request)) ? store.get(id) : store.readable(id);
    }
    @PostMapping("/runs")
    public SimulationRunStore.Run start(HttpServletRequest request,@RequestBody Start input) {
        return jobs.create(operator(request).memberId(),input.requestKey,input.config);
    }
    @PostMapping("/runs/{id}/rerun")
    public SimulationRunStore.Run rerun(HttpServletRequest request,@PathVariable UUID id,@RequestBody Restart input) {
        return jobs.rerun(operator(request).memberId(),input.requestKey,id);
    }
    @PostMapping("/runs/{id}/cancel")
    public SimulationRunStore.Run cancel(HttpServletRequest request,@PathVariable UUID id) {
        operator(request);
        return jobs.cancel(id);
    }
    @PostMapping("/runs/{id}/archive")
    public SimulationRunStore.Run archive(HttpServletRequest request,@PathVariable UUID id) {
        operator(request);
        return jobs.archive(id);
    }
    @GetMapping("/templates")
    public List<SimulationRunStore.Template> templates(HttpServletRequest request) {
        var user = demo(request);
        return access.canOperate(request,user) ? store.templates(user.memberId()) : List.of();
    }
    @PostMapping("/templates")
    public SimulationRunStore.Template createTemplate(HttpServletRequest request,@RequestBody SaveTemplate input) {
        return jobs.saveTemplate(operator(request).memberId(),null,input.name,input.config);
    }
    @PatchMapping("/templates/{id}")
    public SimulationRunStore.Template updateTemplate(HttpServletRequest request,@PathVariable UUID id,@RequestBody SaveTemplate input) {
        return jobs.saveTemplate(operator(request).memberId(),id,input.name,input.config);
    }

    private CommunityViewer.Member demo(HttpServletRequest request) {
        if (!viewers.demo()) throw new ResponseStatusException(NOT_FOUND);
        var member = viewers.member(request);
        if (!access.available(member)) throw new ResponseStatusException(NOT_FOUND);
        return member;
    }

    private CommunityViewer.Member operator(HttpServletRequest request) {
        var member = demo(request);
        if (!access.canOperate(request,member)) throw new ResponseStatusException(FORBIDDEN);
        return member;
    }
}
