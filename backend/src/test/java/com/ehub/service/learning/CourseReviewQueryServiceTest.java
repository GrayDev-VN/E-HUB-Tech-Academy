package com.ehub.service.learning;

import com.ehub.dto.course.CourseSummary;
import com.ehub.dto.learning.CourseReviewResponse;
import com.ehub.entity.learning.CourseReview;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.learning.CourseReviewMapper;
import com.ehub.repository.learning.CourseReviewRepository;
import com.ehub.service.course.CourseSummaryProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseReviewQueryServiceTest {
    @Mock private CourseSummaryProvider courses;
    @Mock private CourseReviewRepository reviews;
    @Mock private CourseReviewMapper mapper;
    @InjectMocks private CourseReviewQueryService service;

    @Test
    void listsReviewsForAnExistingCourseWithBoundedPageSize() {
        UUID courseId = UUID.randomUUID();
        CourseReview review = CourseReview.builder().id(UUID.randomUUID()).courseId(courseId)
                .rating(5).content("Rất tốt").build();
        CourseReviewResponse response = new CourseReviewResponse(review.getId(), courseId, 5,
                "Rất tốt", null, null);
        when(courses.findById(courseId)).thenReturn(Optional.of(CourseSummary.builder().id(courseId).build()));
        when(reviews.findByCourseId(org.mockito.ArgumentMatchers.eq(courseId),
                org.mockito.ArgumentMatchers.any(Pageable.class))).thenAnswer(invocation ->
                new PageImpl<>(List.of(review), invocation.getArgument(1), 1));
        when(mapper.toResponse(review)).thenReturn(response);

        var result = service.getCourseReviews(courseId, PageRequest.of(2, 200));

        assertEquals(List.of(response), result.items());
        assertEquals(2, result.page());
        assertEquals(50, result.size());
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(reviews).findByCourseId(org.mockito.ArgumentMatchers.eq(courseId), pageable.capture());
        assertEquals(Sort.Direction.DESC, pageable.getValue().getSort().getOrderFor("createdAt").getDirection());
        assertEquals(Sort.Direction.DESC, pageable.getValue().getSort().getOrderFor("id").getDirection());
    }

    @Test
    void returnsCourseNotFoundWithoutQueryingReviews() {
        UUID courseId = UUID.randomUUID();
        when(courses.findById(courseId)).thenReturn(Optional.empty());

        BaseException error = assertThrows(BaseException.class,
                () -> service.getCourseReviews(courseId, PageRequest.of(0, 10)));

        assertEquals(ErrorCode.COURSE_NOT_FOUND, error.getErrorCode());
        verify(reviews, never()).findByCourseId(org.mockito.ArgumentMatchers.eq(courseId),
                org.mockito.ArgumentMatchers.any(Pageable.class));
    }
}
