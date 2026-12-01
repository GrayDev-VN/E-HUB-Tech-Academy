package com.ehub.service;

import com.ehub.dto.CategoryResponse;
import com.ehub.mapper.CategoryMapper;
import com.ehub.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public List<CategoryResponse> findAll() {
        return categoryRepository.findAll()
                //stream() duyệt danh sách đó. map(...) đổi từng Entity thành một CategoryResponse. toList() gom kết quả thành danh sách để Controller trả về.
                .stream()
                .map(categoryMapper::toResponse)
                .toList();

    };

}
