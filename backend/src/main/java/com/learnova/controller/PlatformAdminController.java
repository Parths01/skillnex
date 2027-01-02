package com.learnova.controller;

import com.learnova.service.PlatformTelemetryService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class PlatformAdminController {
    private final PlatformTelemetryService telemetry;
    public PlatformAdminController(PlatformTelemetryService telemetry) { this.telemetry = telemetry; }
    @GetMapping("/telemetry")
    public Map<String,Object> overview() { return telemetry.overview(); }
    @GetMapping("/health")
    public Map<String,Object> health() { return telemetry.health(); }
}
