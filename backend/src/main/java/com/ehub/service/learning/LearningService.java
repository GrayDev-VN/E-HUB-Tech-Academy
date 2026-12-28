package com.ehub.service.learning;

import com.ehub.dto.course.CourseSummary;
import com.ehub.dto.course.CourseVideoInfo;
import com.ehub.dto.learning.CourseLearningResponse;
import com.ehub.dto.learning.LearningVideoResponse;
import com.ehub.dto.learning.MediaAccessResponse;
import com.ehub.dto.user.LearnerContext;
import com.ehub.entity.enrollment.EnrollmentStatus;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.ehub.service.course.CourseMediaService;
import com.ehub.service.course.CourseSummaryProvider;
import com.ehub.service.course.CourseVideoProvider;
import com.ehub.service.user.CurrentLearnerProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class LearningService {
    private static final Duration MEDIA_ACCESS_TTL = Duration.ofMinutes(5);

    private final CurrentLearnerProvider currentLearnerProvider;
    private final CourseSummaryProvider courseSummaryProvider;
    private final CourseVideoProvider courseVideoProvider;
    private final VideoPlaybackUrlProvider videoPlaybackUrlProvider;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseMediaService courseMediaService;

    @Transactional(readOnly = true)
    public CourseLearningResponse getCourseLearning(UUID courseId, boolean includePlaybackUrls) {
        LearnerContext learner = requireActiveLearner();
        requireCourse(courseId);
        requireCourseAccess(learner, courseId);

        List<LearningVideoResponse> videos = courseVideoProvider.findByCourseId(courseId).stream()
                .sorted(Comparator.comparing(CourseVideoInfo::position))
                .map(video -> new LearningVideoResponse(video.id(), video.title(), video.position(),
                        includePlaybackUrls ? playbackUrl(video) : null))
                .toList();
        return new CourseLearningResponse(courseId, videos, courseMediaService.listAttachments(courseId));
    }

    @Transactional(readOnly = true)
    public MediaAccessResponse getVideoAccess(UUID courseId, UUID courseVideoId) {
        LearnerContext learner = requireActiveLearner();
        requireCourse(courseId);
        requireCourseAccess(learner, courseId);
        var candidate = courseVideoId == null ? courseVideoProvider.findFirstInCourse(courseId)
                : courseVideoProvider.findById(courseVideoId);
        CourseVideoInfo video = candidate
                .filter(item -> item.courseId().equals(courseId))
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND));
        Instant expiresAt = Instant.now().plus(MEDIA_ACCESS_TTL);
        return new MediaAccessResponse(playbackUrl(video), expiresAt);
    }

    private String playbackUrl(CourseVideoInfo video) {
        return videoPlaybackUrlProvider.getPlaybackUrl(video)
                .orElseThrow(() -> new BaseException(ErrorCode.MEDIA_PLAYBACK_UNAVAILABLE));
    }

    private LearnerContext requireActiveLearner() {
        LearnerContext learner = currentLearnerProvider.getCurrentLearner();
        if (learner == null || learner.getUserId() == null
                || (!"LEARNER".equals(learner.getRole()) && !"ADMIN".equals(learner.getRole()))
                || !"ACTIVE".equals(learner.getStatus())) {
            throw new BaseException(ErrorCode.LEARNER_ACCESS_DENIED);
        }
        return learner;
    }

    private CourseSummary requireCourse(UUID courseId) {
        return courseSummaryProvider.findById(courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
    }

    private void requireCourseAccess(LearnerContext learner, UUID courseId) {
        if ("ADMIN".equals(learner.getRole())) return;
        enrollmentRepository.findByUserIdAndCourseId(learner.getUserId(), courseId)
                .filter(enrollment -> enrollment.getStatus() == EnrollmentStatus.ACTIVE)
                .orElseThrow(() -> new BaseException(ErrorCode.LEARNING_ACCESS_DENIED));
    }
}
