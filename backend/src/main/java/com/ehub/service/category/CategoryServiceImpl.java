package com.ehub.service.category;

import com.ehub.common.PageData;
import com.ehub.service.category.CategoryService;
import com.ehub.dto.category.CategoryRequest;
import com.ehub.dto.category.CategoryResponse;
import com.ehub.entity.category.Category;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.category.CategoryMapper;
import com.ehub.repository.category.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService{

        private static final int MAX_PAGE_SIZE = 100;
        private static final Set<String> SORTABLE_FIELDS = Set.of("name", "slug", "createdAt");

        private final CategoryRepository categoryRepository;
        private final CategoryMapper categoryMapper;

        @Override
        public List<CategoryResponse> findAll() {
            return categoryRepository.findAll()
                    .stream()
                    .map(categoryMapper::toResponse)
                    .toList();
        }

        @Override
        public PageData<CategoryResponse> getPage(Pageable pageable) {
            Pageable safePagable = sanitize(pageable);
            return PageData.from(
                    categoryRepository.findAll(safePagable)
                            .map(categoryMapper::toResponse));
        }

        @Override
        public CategoryResponse getById(UUID id) {
            return categoryMapper.toResponse(findCategory(id));
        }

        @Transactional
        @Override
        public CategoryResponse create(CategoryRequest request) {
            if (request.name() == null || request.slug() == null) {
                throw new BaseException(ErrorCode.VALIDATION_FAILED);
            }
            if (categoryRepository.existsBySlug(request.slug())) {
                throw new BaseException(ErrorCode.CATEGORY_SLUG_ALREADY_EXISTS);
            }
            Category category = categoryMapper.toEntity(request);
            try {
                Category saved = categoryRepository.saveAndFlush(category);
                return categoryMapper.toResponse(saved);
            } catch (DataIntegrityViolationException e) {
                throw new BaseException(ErrorCode.CATEGORY_SLUG_ALREADY_EXISTS);
            }
        }

        @Transactional
        @Override
        public CategoryResponse update(UUID id, CategoryRequest request) {
            Category category = findCategory(id);
            if (request.slug() != null
                    && categoryRepository.existsBySlugAndIdNot(request.slug(), id)) {
                throw new BaseException(ErrorCode.CATEGORY_SLUG_ALREADY_EXISTS);
            }
            categoryMapper.updateEntity(request, category);
            try {
                categoryRepository.flush();
            } catch (DataIntegrityViolationException e) {
                throw new BaseException(ErrorCode.CATEGORY_SLUG_ALREADY_EXISTS);
            }
            return categoryMapper.toResponse(category);
        }

        @Transactional
        @Override
        public void delete(UUID id) {
            Category category = findCategory(id);
            if (categoryRepository.hasCourse(id)) {
                throw new BaseException(ErrorCode.CATEGORY_HAS_COURSE);
            }
            try {
                categoryRepository.delete(category);
                categoryRepository.flush();
            } catch (DataIntegrityViolationException e) {
                throw new BaseException(ErrorCode.CATEGORY_HAS_COURSE);
            }
        }

        private Category findCategory(UUID id) {
            return categoryRepository.findById(id)
                    .orElseThrow(() -> new BaseException(ErrorCode.CATEGORY_NOT_FOUND));
        }

        private Pageable sanitize(Pageable pageable) {
            List<Sort.Order> orders = pageable.getSort()
                    .filter(oder -> SORTABLE_FIELDS.contains(oder.getProperty()))
                    .toList();
            Sort sort = orders.isEmpty()
                    ? Sort.by(Sort.Direction.DESC, "createdAt")
                    : Sort.by(orders);
            int size = Math.min(pageable.getPageSize(), MAX_PAGE_SIZE);
            return PageRequest.of(pageable.getPageNumber(), size, sort);
        }
}