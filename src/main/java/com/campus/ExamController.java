package com.campus;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class ExamController {

    private final AtomicInteger violations = new AtomicInteger(0);

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of(
            "status", "UP",
            "violations", violations.get()
        );
    }

    @PostMapping("/api/violation")
    public Map<String, Object> recordViolation(@RequestBody Map<String, String> payload) {
        int total = violations.incrementAndGet();
        return Map.of(
            "recorded", true,
            "reason", payload.getOrDefault("reason", "TAB_HIDDEN"),
            "totalViolations", total
        );
    }
}