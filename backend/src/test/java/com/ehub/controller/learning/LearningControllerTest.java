package com.ehub.controller.learning;

import com.ehub.common.PageData;
import com.ehub.dto.learning.CourseReviewRequest;
import com.ehub.dto.learning.CourseReviewResponse;
import com.ehub.dto.learning.NoteResponse;
import com.ehub.service.learning.CourseReviewQueryService;
import com.ehub.service.learning.LearningService;
import com.ehub.service.learning.PrivateLearningDataService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LearningControllerTest {
    private final LearningService learningService = mock(LearningService.class);
    private final PrivateLearningDataService privateLearningData = mock(PrivateLearningDataService.class);
    private final CourseReviewQueryService courseReviewQueryService = mock(CourseReviewQueryService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new LearningController(learningService, privateLearningData, courseReviewQueryService))
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .build();

    @Test
    void publicCourseReviewsUseApiResponseAndPageData() throws Exception {
        UUID courseId = UUID.randomUUID();
        when(courseReviewQueryService.getCourseReviews(eq(courseId), any(Pageable.class)))
                .thenReturn(new PageData<>(List.of(), 0, 10, 0, 0));

        mvc.perform(get("/api/v1/courses/{courseId}/reviews", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.items").isArray())
                .andExpect(jsonPath("$.result.page").value(0))
                .andExpect(jsonPath("$.result.size").value(10));

        verify(courseReviewQueryService).getCourseReviews(eq(courseId), any(Pageable.class));
    }

    @Test
    void courseNotesRouteUsesCourseVideoAwarePagedService() throws Exception {
        UUID courseId = UUID.randomUUID();
        when(privateLearningData.listCourseNotes(eq(courseId), isNull(), eq(0), eq(20)))
                .thenReturn(new PageData<>(List.<NoteResponse>of(), 0, 20, 0, 0));

        mvc.perform(get("/api/v1/courses/{courseId}/notes", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.items").isArray())
                .andExpect(jsonPath("$.result.size").value(20));

        verify(privateLearningData).listCourseNotes(eq(courseId), isNull(), eq(0), eq(20));
    }

    @Test
    void wbsReviewWriteAliasUsesTheExistingPrivateReviewFlow() throws Exception {
        UUID courseId = UUID.randomUUID();
        CourseReviewResponse response = new CourseReviewResponse(UUID.randomUUID(), courseId, 4,
                "Hữu ích", null, null);
        when(privateLearningData.saveReview(eq(courseId), any(CourseReviewRequest.class))).thenReturn(response);

        mvc.perform(put("/api/v1/courses/{courseId}/reviews/me", courseId)
                        .contentType("application/json")
                        .content("{\"rating\":4,\"content\":\"Hữu ích\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.rating").value(4));

        verify(privateLearningData).saveReview(eq(courseId), any(CourseReviewRequest.class));
    }
}
