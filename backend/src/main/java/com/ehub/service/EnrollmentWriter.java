package com.ehub.service;

import com.ehub.entity.Enrollment;
import com.ehub.entity.EnrollmentSource;
import com.ehub.entity.EnrollmentStatus;
import com.ehub.repository.EnrollmentRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@AllArgsConstructor
public class EnrollmentWriter {
    private final EnrollmentRepository enrollmentRepository;

    @Transactional
    public Enrollment createFreeEnrollment(UUID userId, UUID courseId) {
        Enrollment enrollment = Enrollment.builder()
                .userId(userId)
                .courseId(courseId)
                .source(EnrollmentSource.FREE)
                .status(EnrollmentStatus.ACTIVE)
                .enrolledAt(Instant.now())
                .build();

        return enrollmentRepository.saveAndFlush(enrollment);
    }

    @Transactional
    public Enrollment reactivate(Enrollment enrollment) {
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setEnrolledAt(Instant.now());
        enrollment.setRevokedAt(null);
        return enrollmentRepository.saveAndFlush(enrollment);
    }
}
