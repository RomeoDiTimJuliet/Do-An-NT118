package com.example.demo.dto;

import java.time.OffsetDateTime;

/** Thong tin mot ma khoa de hien thi (khong lo khoa hay credential id). */
public record PasskeyInfo(
        Long id,
        String name,
        OffsetDateTime createdAt,
        OffsetDateTime lastUsedAt
) {
}
