package com.ehub.controller.enrollment;

import com.ehub.common.ApiResponse;
import com.ehub.dto.enrollment.EnrollmentResponse;
import com.ehub.dto.enrollment.MyCourseResponse;
import com.ehub.service.enrollment.EnrollmentService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@AllArgsConstructor
public class EnrollmentController {
    private final EnrollmentService enrollmentService;

    @PostMapping("/courses/{courseId}/enroll")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> enrollFree(
            @PathVariable UUID courseId
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(enrollmentService.enrollFree(courseId))
        );
    }

    @GetMapping("/me/courses")
    public ResponseEntity<ApiResponse<Page<MyCourseResponse>>> getMyCourses(
            Pageable pageable
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(enrollmentService.getMyCourses(pageable))
        );
    }
}
