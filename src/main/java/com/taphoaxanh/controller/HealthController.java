package com.taphoaxanh.controller;

import com.taphoaxanh.repository.CategoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {

    private final CategoryRepository categoryRepository;

    public HealthController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        try {
            long categories = categoryRepository.count();
            status.put("status", "UP");
            status.put("database", "UP");
            status.put("categories", categories);
            status.put("timestamp", Instant.now().toString());
            return ResponseEntity.ok(status);
        } catch (Exception ex) {
            status.put("status", "DOWN");
            status.put("database", "DOWN");
            status.put("timestamp", Instant.now().toString());
            return ResponseEntity.status(503).body(status);
        }
    }
}
