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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@AllArgsConstructor
public class EnrollmentService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> COURSE_LIST_SORT_FIELDS = Set.of("enrolledAt", "courseId", "id");
    private final EnrollmentRepository enrollmentRepository;
    private final CurrentLearnerProvider currentLearnerProvider;
    private final CourseSummaryProvider courseSummaryProvider;
    private final EnrollmentMapper enrollmentMapper;

    @Transactional
    public EnrollmentResponse enrollFree(UUID courseId) {
        LearnerContext learner = requireActiveLearner();
        CourseSummary course = courseSummaryProvider.lockForEnrollment(courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
        requireFreeCourse(course);

        enrollmentRepository.insertFreeIfAbsent(learner.getUserId(), courseId);
        Enrollment enrollment = enrollmentRepository.lockByUserIdAndCourseId(learner.getUserId(), courseId)
                .orElseThrow(() -> new IllegalStateException("Enrollment insert was not visible"));
        return enrollmentMapper.toResponse(resolveExistingEnrollment(enrollment));
    }

    @Transactional(readOnly = true)
    public Page<MyCourseResponse> getMyCourses(Pageable pageable) {
        LearnerContext learner = requireActiveLearner();
        Page<Enrollment> page = enrollmentRepository.findByUserIdAndStatus(
                learner.getUserId(), EnrollmentStatus.ACTIVE, learningPage(pageable));
        Map<UUID, CourseSummary> courses = courseSummaryProvider.findByIds(
                page.getContent().stream().map(Enrollment::getCourseId).distinct().toList());
        return page.map(enrollment -> {
            CourseSummary course = courses.get(enrollment.getCourseId());
            if (course == null) throw new BaseException(ErrorCode.COURSE_NOT_FOUND);
            return enrollmentMapper.toMyCourseResponse(enrollment, course);
        });
    }

    private Pageable learningPage(Pageable pageable) {
        Sort sort = pageable.getSortOr(Sort.by(Sort.Direction.DESC, "enrolledAt"));
        if (sort.stream().anyMatch(order -> !COURSE_LIST_SORT_FIELDS.contains(order.getProperty()))) {
            throw new BaseException(ErrorCode.VALIDATION_FAILED);
        }
        if (sort.getOrderFor("id") == null) sort = sort.and(Sort.by("id"));
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE), sort);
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
            enrollment.setStatus(EnrollmentStatus.ACTIVE);
            enrollment.setEnrolledAt(Instant.now().truncatedTo(ChronoUnit.MICROS));
            enrollment.setRevokedAt(null);
            return enrollment;
        }
        throw new BaseException(ErrorCode.FREE_ENROLLMENT_NOT_ALLOWED);
    }
}
