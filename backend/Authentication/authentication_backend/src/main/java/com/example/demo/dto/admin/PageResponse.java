package com.example.demo.dto.admin;

import java.util.List;
import java.util.function.Function;

/**
 * Kieu tra ve chung cho cac danh sach co phan trang.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious
) {

    public static <E, T> PageResponse<T> of(
            org.springframework.data.domain.Page<E> page,
            Function<E, T> mapper
    ) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext(),
                page.hasPrevious()
        );
    }
}
