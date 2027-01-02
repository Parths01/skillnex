package com.learnova.controller;

import com.learnova.service.PlatformTelemetryService;
import com.learnova.service.AdminClassDirectoryService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class PlatformAdminController {
    private final PlatformTelemetryService telemetry;
    private final AdminClassDirectoryService classes;
    public PlatformAdminController(PlatformTelemetryService telemetry, AdminClassDirectoryService classes) {
        this.telemetry = telemetry;
        this.classes = classes;
    }
    @GetMapping("/telemetry")
    public Map<String,Object> overview() { return telemetry.overview(); }
    @GetMapping("/health")
    public Map<String,Object> health() { return telemetry.health(); }

    @GetMapping("/classes")
    public Page<AdminClassDirectoryService.ClassSummary> classes(@RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return classes.classes(query, page, size);
    }
    @GetMapping("/classes/{id}/roster")
    public Page<AdminClassDirectoryService.RosterRow> roster(@PathVariable long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return classes.roster(id, page, size);
    }
    @GetMapping("/classes/{id}/subjects")
    public Page<AdminClassDirectoryService.SubjectAssignment> subjects(@PathVariable long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return classes.subjects(id, page, size);
    }
}
