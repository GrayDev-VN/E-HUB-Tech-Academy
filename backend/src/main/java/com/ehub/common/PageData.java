package com.ehub.common;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageData<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageData<T> from(Page<T> source) {
        return new PageData<>(
                source.getContent(), source.getNumber(), source.getSize(),
                source.getTotalElements(), source.getTotalPages()
        );
    }
}
