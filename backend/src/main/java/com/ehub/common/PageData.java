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
    public static <T> PageData<T>  buildPageData(Page<T> page) {
        return new PageData<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}

