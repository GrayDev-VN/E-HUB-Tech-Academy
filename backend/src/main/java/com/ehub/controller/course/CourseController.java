package com.ehub.controller.course;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
import com.ehub.dto.course.CourseResponse;
import com.ehub.dto.course.CourseSearchRequest;
import com.ehub.service.course.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageData<CourseResponse>>> search(
            @Valid @ModelAttribute CourseSearchRequest criteria,         // q, categoryId, priceType, minPrice, maxPrice
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(courseService.search(criteria, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CourseResponse>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(courseService.getPublicById(id)));
    }

    @GetMapping("/{id}/cover")
    public ResponseEntity<Void> cover(@PathVariable UUID id) {
        String url = courseService.getCoverUrl(id);
        if (url == null) return ResponseEntity.notFound().build();
        return ResponseEntity.status(302).cacheControl(CacheControl.noStore()).location(URI.create(url)).build();
    }
}
