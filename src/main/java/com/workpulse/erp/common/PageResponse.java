package com.workpulse.erp.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Simple, predictable pagination envelope used by list endpoints across all ERP modules.
 * Wrapping Spring's Page avoids leaking internal PageImpl serialization details to API clients.
 */
public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalItems,
        int totalPages
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
