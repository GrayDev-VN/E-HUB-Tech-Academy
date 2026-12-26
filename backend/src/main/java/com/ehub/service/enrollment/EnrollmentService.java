package com.ehub.service.enrollment;

import com.ehub.service.course.CourseSummaryProvider;
import com.ehub.service.user.CurrentLearnerProvider;
import com.ehub.dto.course.CourseSummary;
import com.ehub.dto.enrollment.EnrollmentResponse;
import com.ehub.dto.user.LearnerContext;
import com.ehub.dto.enrollment.MyCourseResponse;
import com.ehub.entity.enrollment.Enrollment;
import com.ehub.entity.enrollment.EnrollmentSource;
import com.ehub.entity.enrollment.EnrollmentStatus;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.enrollment.EnrollmentMapper;
import com.ehub.repository.enrollment.EnrollmentRepository;
import lombok.AllArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@AllArgsConstructor
public class EnrollmentService {
    private final EnrollmentRepository enrollmentRepository;
    private final CurrentLearnerProvider currentLearnerProvider;
    private final CourseSummaryProvider courseSummaryProvider;
    private final EnrollmentMapper enrollmentMapper;
    private final EnrollmentWriter enrollmentWriter;

    public EnrollmentResponse enrollFree(UUID courseId) {
        LearnerContext learner = requireActiveLearner();
        CourseSummary course = courseSummaryProvider.findById(courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
        requireFreeCourse(course);

        Enrollment existing = enrollmentRepository
                .findByUserIdAndCourseId(learner.getUserId(), courseId)
                .orElse(null);

        if (existing != null) {
            return enrollmentMapper.toResponse(resolveExistingEnrollment(existing));
        }

        try {
            return enrollmentMapper.toResponse(
                    enrollmentWriter.createFreeEnrollment(learner.getUserId(), courseId)
            );
        } catch (DataIntegrityViolationException exception) {
            // Ràng buộc duy nhất trong DB ngăn ghi danh trùng khi nhiều request chạy cùng lúc.
            Enrollment concurrentEnrollment = enrollmentRepository
                    .findByUserIdAndCourseId(learner.getUserId(), courseId)
                    .orElseThrow(() -> exception);
            return enrollmentMapper.toResponse(resolveExistingEnrollment(concurrentEnrollment));
        }
    }

    public Page<MyCourseResponse> getMyCourses(Pageable pageable) {
        LearnerContext learner = requireActiveLearner();
        return enrollmentRepository
                .findByUserIdAndStatus(learner.getUserId(), EnrollmentStatus.ACTIVE, pageable)
                .map(enrollment -> {
                    CourseSummary course = courseSummaryProvider.findById(enrollment.getCourseId())
                            .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
                    return enrollmentMapper.toMyCourseResponse(enrollment, course);
                });
    }

    private LearnerContext requireActiveLearner() {
        LearnerContext learner = currentLearnerProvider.getCurrentLearner();
        if (learner == null
                || learner.getUserId() == null
                || !"LEARNER".equals(learner.getRole())
                || !"ACTIVE".equals(learner.getStatus())) {
            throw new BaseException(ErrorCode.LEARNER_ACCESS_DENIED);
        }
        return learner;
    }

    private void requireFreeCourse(CourseSummary course) {
        if (!"FREE".equals(course.getType())
                || course.getPrice() == null
                || course.getPrice().compareTo(BigDecimal.ZERO) != 0) {
            throw new BaseException(ErrorCode.FREE_ENROLLMENT_NOT_ALLOWED);
        }
    }

    private Enrollment resolveExistingEnrollment(Enrollment enrollment) {
        if (enrollment.getStatus() == EnrollmentStatus.ACTIVE) {
            return enrollment;
        }
        if (enrollment.getStatus() == EnrollmentStatus.REVOKED
                && enrollment.getSource() == EnrollmentSource.FREE) {
            return enrollmentWriter.reactivate(enrollment);
        }
        throw new BaseException(ErrorCode.FREE_ENROLLMENT_NOT_ALLOWED);
    }
}
