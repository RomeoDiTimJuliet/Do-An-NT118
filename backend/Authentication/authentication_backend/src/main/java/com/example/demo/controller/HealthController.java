package com.example.demo.controller;

import com.example.demo.common.ApiResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

/**
 * Kiem tra nhanh xem API con song. Khong tra ve du lieu nhay cam.
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "API đang hoạt động",
                Map.of(
                        "status", "UP",
                        "time", OffsetDateTime.now(ZoneOffset.UTC)
                )
        ));
    }
}
