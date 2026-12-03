package com.ehub.service;

import com.ehub.dto.CategoryResponse;
import com.ehub.entity.Category;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.CategoryMapper;
import com.ehub.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public CategoryService(
            CategoryRepository categoryRepository,
            CategoryMapper categoryMapper
    ){
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
    }

    public CategoryResponse getById(UUID id){
        Category category = categoryRepository.findById(id)
                .orElseThrow(() ->
                        new BaseException(ErrorCode.CATEGORY_NOT_FOUND)
                        );

        return categoryMapper.toResponse(category);
    }
}
