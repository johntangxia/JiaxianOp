package com.jiaxian.analytics.management;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api")
public class ManagementSettingsController {
    private final ManagementSettingsService service;
    public ManagementSettingsController(ManagementSettingsService service) { this.service=service; }
    public record OwnerRequest(String department) {}
    @GetMapping("/management/settings")
    public ManagementSettingsService.Settings settings() { return service.settings(); }
    @PutMapping("/admin/management/channel-owners/{id}")
    public void owner(@PathVariable long id,@RequestBody OwnerRequest request) { service.saveOwner(id,request.department()); }
    @PutMapping("/admin/management/targets")
    public void target(@RequestBody ManagementSettingsRepository.Target request) { service.saveTarget(request); }
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public java.util.Map<String,String> invalid(IllegalArgumentException e) { return java.util.Map.of("message",e.getMessage()); }
}
