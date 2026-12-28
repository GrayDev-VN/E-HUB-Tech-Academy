package com.ehub.repository.enrollment;

import com.ehub.entity.enrollment.Enrollment;
import com.ehub.entity.enrollment.EnrollmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    boolean existsByCourseId(UUID courseId);

    Optional<Enrollment> findByUserIdAndCourseId(UUID userId, UUID courseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enrollment e where e.userId = :userId and e.courseId = :courseId")
    Optional<Enrollment> lockByUserIdAndCourseId(@Param("userId") UUID userId, @Param("courseId") UUID courseId);

    @Modifying
    @Query(value = """
            insert into enrollments (user_id, course_id, source, status)
            values (:userId, :courseId, 'FREE', 'ACTIVE')
            on conflict (user_id, course_id) do nothing
            """, nativeQuery = true)
    void insertFreeIfAbsent(@Param("userId") UUID userId, @Param("courseId") UUID courseId);

    Page<Enrollment> findByUserIdAndStatus(
            UUID userId,
            EnrollmentStatus status,
            Pageable pageable
    );
}
