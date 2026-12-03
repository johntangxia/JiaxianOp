package com.jiaxian.analytics.community.simulation;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@ConditionalOnProperty(name = "community.simulations.enabled", havingValue = "true")
public class SimulationDestinationController {
    private final SimulationDestinations destinations;

    public SimulationDestinationController(SimulationDestinations destinations) {
        this.destinations = destinations;
    }

    @GetMapping("/api/community/operations/visit-flow/destinations")
    public List<SimulationDestinations.Destination> destinations(
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam String prefix) {
        return destinations.read(from,to,prefix);
    }
}
