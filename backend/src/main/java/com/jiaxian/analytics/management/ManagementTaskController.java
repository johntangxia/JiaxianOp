package com.jiaxian.analytics.management;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ManagementTaskController {
    private final ManagementTaskService service;
    public ManagementTaskController(ManagementTaskService service) { this.service=service; }
    public record ReviewRequest(String summary) {}
    @GetMapping("/management/tasks")
    public ManagementTaskService.Tasks tasks(@RequestParam(required=false) String department) { return service.tasks(department); }
    @GetMapping("/growth/tasks/{id}/review")
    public Map<String,Object> review(@PathVariable long id) {
        var result=new java.util.HashMap<String,Object>();result.put("review",service.review(id));return result;
    }
    @PutMapping("/admin/growth/tasks/{id}/review")
    public ManagementTaskService.Review save(@PathVariable long id,@RequestBody ReviewRequest request) {
        return service.saveReview(id,request.summary());
    }
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> invalid(IllegalArgumentException e) { return Map.of("message",e.getMessage()); }
}
