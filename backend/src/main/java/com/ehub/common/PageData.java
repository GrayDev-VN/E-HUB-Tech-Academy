package com.ehub.common;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageData<T> (
        List<T> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageData<T> of(List<T> items, int page, int size, long total) {
        return new PageData<>(items, page, size, total, (int) Math.ceil((double) total / size));
    }

    public static <T> PageData<T>  from(Page<T> page) {
        return new PageData<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
