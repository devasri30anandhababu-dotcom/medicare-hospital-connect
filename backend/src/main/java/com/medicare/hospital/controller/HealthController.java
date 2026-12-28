package com.medicare.hospital.controller;

import com.medicare.hospital.service.AvailabilityService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> checkHealth() {
        boolean dbUp = false;
        try (Connection conn = dataSource.getConnection()) {
            dbUp = conn.isValid(2);
        } catch (Exception ignored) {
            dbUp = false;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", dbUp ? "UP" : "DEGRADED");
        body.put("application", "MediCare - Hospital Connect");
        body.put("database", dbUp ? "CONNECTED" : "UNAVAILABLE");
        body.put("timezone", AvailabilityService.TIMEZONE_ID);
        body.put("timestamp", ZonedDateTime.now(AvailabilityService.IST_ZONE).toOffsetDateTime().toString());
        return dbUp ? ResponseEntity.ok(body) : ResponseEntity.status(503).body(body);
    }
}
