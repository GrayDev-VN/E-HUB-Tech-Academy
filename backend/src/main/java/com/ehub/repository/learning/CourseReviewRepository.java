package com.ehub.repository.learning;

import com.ehub.entity.learning.CourseReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CourseReviewRepository extends JpaRepository<CourseReview, UUID> {
    Optional<CourseReview> findByUserIdAndCourseId(UUID userId, UUID courseId);

    Page<CourseReview> findByCourseId(UUID courseId, Pageable pageable);
}
