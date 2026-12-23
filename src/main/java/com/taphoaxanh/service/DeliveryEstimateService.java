package com.taphoaxanh.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taphoaxanh.model.DeliveryMethod;
import com.taphoaxanh.util.AppUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Estimates delivery distance & ETA using Google Maps Distance Matrix API when configured,
 * with a deterministic Vietnam / HCMC zone fallback when no API key is provided.
 */
@Service
public class DeliveryEstimateService {

    private static final Logger log = LoggerFactory.getLogger(DeliveryEstimateService.class);
    private static final DateTimeFormatter ETA_FMT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @Value("${app.google.maps.api-key:}")
    private String googleMapsApiKey;

    @Value("${app.store.origin-address:Số 1 Võ Văn Ngân, Phường Linh Chiểu, TP. Thủ Đức, TP. Hồ Chí Minh}")
    private String storeOriginAddress;

    public String getStoreOriginAddress() {
        return storeOriginAddress;
    }

    public String buildGoogleMapsDirectionsUrl(String destinationAddress) {
        String origin = URLEncoder.encode(storeOriginAddress, StandardCharsets.UTF_8);
        String dest = URLEncoder.encode(destinationAddress == null ? "" : destinationAddress.trim(), StandardCharsets.UTF_8);
        return "https://www.google.com/maps/dir/?api=1&origin=" + origin + "&destination=" + dest + "&travelmode=driving";
    }

    public DeliveryEstimate estimate(String destinationAddress, DeliveryMethod method) {
        DeliveryMethod effectiveMethod = method != null ? method : DeliveryMethod.STANDARD;
        String cleanDest = destinationAddress == null ? "" : destinationAddress.trim();

        // 1. Try real Google Maps Distance Matrix API when key is configured
        if (googleMapsApiKey != null && !googleMapsApiKey.isBlank() && !cleanDest.isEmpty()) {
            DeliveryEstimate googleResult = callGoogleDistanceMatrix(cleanDest, effectiveMethod);
            if (googleResult != null) {
                return googleResult;
            }
        }

        // 2. Smart HCMC / Vietnam zone fallback (zero external billing required)
        return estimateByVietnamZone(cleanDest, effectiveMethod);
    }

    private DeliveryEstimate callGoogleDistanceMatrix(String destination, DeliveryMethod method) {
        try {
            String url = "https://maps.googleapis.com/maps/api/distancematrix/json"
                    + "?origins=" + URLEncoder.encode(storeOriginAddress, StandardCharsets.UTF_8)
                    + "&destinations=" + URLEncoder.encode(destination, StandardCharsets.UTF_8)
                    + "&mode=driving&language=vi&region=vn"
                    + "&key=" + URLEncoder.encode(googleMapsApiKey.trim(), StandardCharsets.UTF_8);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(4))
                    .GET()
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                return null;
            }
            JsonNode root = MAPPER.readTree(resp.body());
            if (!"OK".equals(root.path("status").asText())) {
                return null;
            }
            JsonNode element = root.path("rows").path(0).path("elements").path(0);
            if (!"OK".equals(element.path("status").asText())) {
                return null;
            }

            double distanceKm = Math.round((element.path("distance").path("value").asDouble() / 1000.0) * 10.0) / 10.0;
            int driveMinutes = Math.max(10, (int) Math.round(element.path("duration").path("value").asDouble() / 60.0));
            return buildEstimateFromMetrics(distanceKm, driveMinutes, method, "Google Maps Distance Matrix API", destination);
        } catch (Exception ex) {
            log.warn("Google Maps Distance Matrix fallback triggered: {}", ex.getMessage());
            return null;
        }
    }

    private DeliveryEstimate estimateByVietnamZone(String destination, DeliveryMethod method) {
        String norm = AppUtils.toNormalizedSearch(destination);
        double distanceKm;
        int driveMinutes;

        if (norm.contains("thu duc") || norm.contains("linh chieu") || norm.contains("vo van ngan")
                || norm.contains("quan 9") || norm.contains("q9") || norm.contains("quan 2") || norm.contains("q2")) {
            distanceKm = 3.5;
            driveMinutes = 15;
        } else if (norm.contains("binh thanh") || norm.contains("phu nhuan") || norm.contains("go vap")
                || norm.contains("quan 1") || norm.contains("q1") || norm.contains("quan 3") || norm.contains("q3")) {
            distanceKm = 9.2;
            driveMinutes = 28;
        } else if (norm.contains("tan binh") || norm.contains("tan phu") || norm.contains("quan 4")
                || norm.contains("quan 5") || norm.contains("quan 7") || norm.contains("quan 10")
                || norm.contains("quan 11") || norm.contains("quan 12") || norm.contains("ho chi minh")
                || norm.contains("tphcm") || norm.contains("tp hcm") || norm.contains("hcm")) {
            distanceKm = 13.8;
            driveMinutes = 38;
        } else if (norm.contains("binh duong") || norm.contains("di an") || norm.contains("thuan an")
                || norm.contains("bien hoa") || norm.contains("dong nai") || norm.contains("long an")) {
            distanceKm = 24.5;
            driveMinutes = 55;
        } else if (norm.isBlank()) {
            distanceKm = 5.0;
            driveMinutes = 20;
        } else {
            // Other provinces
            distanceKm = 180.0;
            driveMinutes = 240;
        }

        return buildEstimateFromMetrics(distanceKm, driveMinutes, method, "Ước tính tuyến đường (Google Maps sẵn sàng)", destination);
    }

    private DeliveryEstimate buildEstimateFromMetrics(double distanceKm,
                                                      int driveMinutes,
                                                      DeliveryMethod method,
                                                      String source,
                                                      String destination) {
        int prepMinutes = 15; // Picking & packing time at store
        int totalMinutes;
        String etaText;
        LocalDateTime etaTime;

        if (method == DeliveryMethod.EXPRESS) {
            totalMinutes = Math.min(120, Math.max(25, prepMinutes + driveMinutes));
            etaTime = LocalDateTime.now().plusMinutes(totalMinutes);
            etaText = "Khoảng " + totalMinutes + " phút (dự kiến " + etaTime.format(ETA_FMT) + ")";
        } else {
            if (distanceKm <= 25.0) {
                totalMinutes = 180 + driveMinutes; // Same-day / next-day ~3-4h window
                etaTime = LocalDateTime.now().plusHours(4);
                etaText = "Trong ngày / 4–8 giờ (dự kiến " + etaTime.format(ETA_FMT) + ")";
            } else {
                totalMinutes = 24 * 60;
                etaTime = LocalDateTime.now().plusDays(2);
                etaText = "1–2 ngày làm việc (dự kiến " + etaTime.format(ETA_FMT) + ")";
            }
        }

        boolean expressRecommended = distanceKm <= 25.0;
        return new DeliveryEstimate(
                distanceKm,
                totalMinutes,
                etaTime,
                etaText,
                source,
                expressRecommended,
                buildGoogleMapsDirectionsUrl(destination)
        );
    }

    public record DeliveryEstimate(
            double distanceKm,
            int estimatedMinutes,
            LocalDateTime estimatedDeliveryAt,
            String etaLabel,
            String source,
            boolean expressRecommended,
            String googleMapsUrl
    ) {
    }
}
