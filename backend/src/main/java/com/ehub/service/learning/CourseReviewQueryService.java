package com.ehub.service.learning;

import com.ehub.common.PageData;
import com.ehub.dto.learning.CourseReviewResponse;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.learning.CourseReviewMapper;
import com.ehub.repository.learning.CourseReviewRepository;
import com.ehub.service.course.CourseSummaryProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CourseReviewQueryService {
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final CourseSummaryProvider courses;
    private final CourseReviewRepository reviews;
    private final CourseReviewMapper mapper;

    @Transactional(readOnly = true)
    public PageData<CourseReviewResponse> getCourseReviews(UUID courseId, Pageable requestedPage) {
        if (courses.findById(courseId).isEmpty()) {
            throw new BaseException(ErrorCode.COURSE_NOT_FOUND);
        }

        int page = Math.max(requestedPage.getPageNumber(), 0);
        int size = requestedPage.isPaged()
                ? Math.min(Math.max(requestedPage.getPageSize(), 1), MAX_PAGE_SIZE)
                : DEFAULT_PAGE_SIZE;
        Pageable safePage = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        return PageData.from(reviews.findByCourseId(courseId, safePage).map(mapper::toResponse));
    }
}
