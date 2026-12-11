package com.ehub.controller;

import com.ehub.common.ApiResponse;
import com.ehub.dto.CourseLearningResponse;
import com.ehub.dto.UpdatePlaybackProgressRequest;
import com.ehub.dto.UpdateVideoCompletionRequest;
import com.ehub.dto.VideoProgressResponse;
import com.ehub.service.LearningService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class LearningController {

    private final LearningService learningService;

    @GetMapping("/courses/{courseId}/learning")
    public ResponseEntity<ApiResponse<CourseLearningResponse>> getCourseLearning(
            @PathVariable UUID courseId
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(learningService.getCourseLearning(courseId))
        );
    }

    @PutMapping("/me/course-videos/{courseVideoId}/progress")
    public ResponseEntity<ApiResponse<VideoProgressResponse>> updatePlaybackProgress(
            @PathVariable UUID courseVideoId,
            @Valid @RequestBody UpdatePlaybackProgressRequest request
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(
                        learningService.updatePlaybackProgress(courseVideoId, request)
                )
        );
    }

    @PutMapping("/me/course-videos/{courseVideoId}/completion")
    public ResponseEntity<ApiResponse<VideoProgressResponse>> updateCompletion(
            @PathVariable UUID courseVideoId,
            @Valid @RequestBody UpdateVideoCompletionRequest request
    ) {
        return ResponseEntity.ok(
                ApiResponse.success(learningService.updateCompletion(courseVideoId, request))
        );
    }
}
