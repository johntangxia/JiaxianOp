package com.jiaxian.analytics.management;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/management")
public class ManagementController {
    private final ManagementService service;
    public ManagementController(ManagementService service) { this.service=service; }
    @GetMapping("/report")
    public ManagementReport report(@RequestParam(defaultValue="MONTH") String period,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate periodStart,
        @RequestParam(required=false) String department) {
        return service.report(period,periodStart,department);
    }
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> invalid(IllegalArgumentException e) { return Map.of("message",e.getMessage()); }
}
