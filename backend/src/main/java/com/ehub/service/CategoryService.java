package com.ehub.service;

import com.ehub.common.PageData;
import com.ehub.dto.CategoryRequest;
import com.ehub.dto.CategoryResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;


public interface CategoryService {
    List<CategoryResponse> findAll();
    PageData<CategoryResponse> getPage(Pageable pageable);
    CategoryResponse getById(UUID id);
    CategoryResponse create(CategoryRequest request);
    CategoryResponse update(UUID id, CategoryRequest request);
    void delete(UUID id);
}