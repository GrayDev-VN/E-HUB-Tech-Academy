package com.ehub.mapper.learning;

import com.ehub.dto.learning.CourseReviewResponse;
import com.ehub.entity.learning.CourseReview;
import org.springframework.stereotype.Component;

@Component
public class CourseReviewMapper {
    public CourseReviewResponse toResponse(CourseReview review) {
        return new CourseReviewResponse(review.getId(), review.getCourseId(), review.getRating(),
                review.getContent(), review.getCreatedAt(), review.getUpdatedAt());
    }
}
