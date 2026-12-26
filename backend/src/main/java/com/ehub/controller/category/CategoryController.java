package com.ehub.controller.category;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.category.CategoryRequest;
import com.ehub.dto.category.CategoryResponse;
import com.ehub.service.category.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CategoryController{

    private final CategoryService categoryService;

    // Danh sách category có phân trang cho trang catalog
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<PageData<CategoryResponse>>> getPublicPage(
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return ResponseEntity.ok(
                ApiResponse.success(categoryService.getPage(pageable)));
    }

    @GetMapping("/admin/categories")
    public ResponseEntity<ApiResponse<PageData<CategoryResponse>>> getPage(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(
                ApiResponse.success(categoryService.getPage(pageable)));
    }

    @GetMapping("/admin/categories/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> getById(
            @PathVariable UUID id) {
        return  ResponseEntity.ok(ApiResponse.success(categoryService.getById(id)));
    }

    @PostMapping("/admin/categories")
    public ResponseEntity<ApiResponse<CategoryResponse>> create(
            @Valid @RequestBody CategoryRequest request){
        CategoryResponse response = categoryService.create(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    @PatchMapping("/admin/categories/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody CategoryRequest request){
        return ResponseEntity.ok(ApiResponse.success(categoryService.update(id, request)));
    }

    @DeleteMapping("/admin/categories/{id}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> delete(
            @PathVariable UUID id) {
        categoryService.delete(id);
        return ResponseEntity.ok(
                ApiResponse.success(Map.of("deleted", true)));
    }
}
