package com.ehub.controller;

import com.ehub.controller.category.CategoryController;
import com.ehub.controller.course.AdminCourseController;
import com.ehub.exception.ErrorCode;
import com.ehub.exception.GlobalExceptionHandler;
import com.ehub.service.category.CategoryService;
import com.ehub.service.course.CourseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CatalogErrorResponseTest {
    private final CourseService courses = mock(CourseService.class);
    private final CategoryService categories = mock(CategoryService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(
                        new AdminCourseController(courses), new CategoryController(categories),
                        new UploadFailureProbe())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private MockMultipartFile metadata(String json) {
        return new MockMultipartFile("metadata", "metadata.json", "application/json",
                json.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile video() {
        return new MockMultipartFile("video", "lesson.mp4", "video/mp4", new byte[]{1});
    }

    private MockMultipartFile validMetadata() {
        return metadata("""
                {"categoryId":"00000000-0000-4000-8000-000000000001",
                 "title":"Java","slug":"java","description":"Description",
                 "syllabusText":"Syllabus","videoTitle":"Introduction"}
                """);
    }

    @Test
    void invalidCourseMetadataReturns400EnvelopeWithoutCallingService() throws Exception {
        mvc.perform(multipart("/api/v1/admin/courses").file(metadata("{}" )).file(video()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verifyNoInteractions(courses);
    }

    @Test
    void missingVideoReturns400Envelope() throws Exception {
        mvc.perform(multipart("/api/v1/admin/courses").file(validMetadata())
                        .file(new MockMultipartFile("thumbnail", "cover.png", "image/png", new byte[]{1})))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));
        verifyNoInteractions(courses);
    }

    @Test
    void missingCoverReturns400WithoutCallingService() throws Exception {
        mvc.perform(multipart("/api/v1/admin/courses").file(validMetadata()).file(video()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));
        verifyNoInteractions(courses);
    }

    @Test
    void missingMetadataReturns400Envelope() throws Exception {
        mvc.perform(multipart("/api/v1/admin/courses").file(video()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));
        verifyNoInteractions(courses);
    }

    @Test
    void invalidUuidReturns400Envelope() throws Exception {
        mvc.perform(get("/api/v1/admin/courses/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));
        verifyNoInteractions(courses);
    }

    @Test
    void malformedCategoryJsonReturns400Envelope() throws Exception {
        mvc.perform(post("/api/v1/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.VALIDATION_FAILED.getCode()));
        verifyNoInteractions(categories);
    }

    @Test
    void oversizedUploadExceptionReturns413Envelope() throws Exception {
        // Kiểm tra advice; MockMvc không áp dụng giới hạn multipart của servlet thật.
        mvc.perform(get("/__test/upload-too-large"))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.code").value(ErrorCode.MEDIA_UPLOAD_TOO_LARGE.getCode()))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.result").doesNotExist());
    }

    @RestController
    static class UploadFailureProbe {
        @GetMapping("/__test/upload-too-large")
        void uploadTooLarge() {
            throw new MaxUploadSizeExceededException(7 * 1024 * 1024);
        }
    }
}
