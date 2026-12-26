package com.ehub.repository.enrollment;

import com.ehub.entity.enrollment.Enrollment;
import com.ehub.entity.enrollment.EnrollmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    boolean existsByCourseId(UUID courseId);

    Optional<Enrollment> findByUserIdAndCourseId(UUID userId, UUID courseId);

    Page<Enrollment> findByUserIdAndStatus(
            UUID userId,
            EnrollmentStatus status,
            Pageable pageable
    );
}
