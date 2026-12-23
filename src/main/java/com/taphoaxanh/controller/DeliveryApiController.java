package com.taphoaxanh.controller;

import com.taphoaxanh.model.DeliveryMethod;
import com.taphoaxanh.service.DeliveryEstimateService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/delivery")
public class DeliveryApiController {

    private final DeliveryEstimateService deliveryEstimateService;

    public DeliveryApiController(DeliveryEstimateService deliveryEstimateService) {
        this.deliveryEstimateService = deliveryEstimateService;
    }

    @PostMapping("/estimate")
    public ResponseEntity<Map<String, Object>> estimate(@RequestBody Map<String, String> body) {
        String address = body.getOrDefault("address", "");
        String methodRaw = body.getOrDefault("deliveryMethod", "STANDARD");
        DeliveryMethod method;
        try {
            method = DeliveryMethod.valueOf(methodRaw.trim().toUpperCase());
        } catch (Exception ex) {
            method = DeliveryMethod.STANDARD;
        }

        DeliveryEstimateService.DeliveryEstimate est = deliveryEstimateService.estimate(address, method);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("distanceKm", est.distanceKm());
        res.put("estimatedMinutes", est.estimatedMinutes());
        res.put("etaLabel", est.etaLabel());
        res.put("source", est.source());
        res.put("expressRecommended", est.expressRecommended());
        res.put("googleMapsUrl", est.googleMapsUrl());
        return ResponseEntity.ok(res);
    }
}
