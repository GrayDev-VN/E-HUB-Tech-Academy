package com.ehub.mapper;

import com.ehub.dto.CategoryResponse;
import com.ehub.entity.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    CategoryResponse toResponse(Category category);
}
