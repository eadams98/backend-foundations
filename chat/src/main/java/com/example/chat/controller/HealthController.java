package com.example.chat.controller;

import com.example.chat.service.HealthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
//@RequestMapping("/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        Map<String, String> healthStatus = healthService.checkHealth();
        return ResponseEntity.ok(healthStatus);
    }

    @GetMapping("/admin/health")
    public ResponseEntity<Map<String, String>> healthCheckAdmin() {
        Map<String, String> healthStatus = healthService.checkHealth();
        return ResponseEntity.ok(healthStatus);
    }

}
