package com.ehub.service;

import com.ehub.dto.CourseLearningResponse;
import com.ehub.dto.CourseSummary;
import com.ehub.dto.CourseVideoInfo;
import com.ehub.dto.LearnerContext;
import com.ehub.dto.LearningVideoResponse;
import com.ehub.dto.UpdatePlaybackProgressRequest;
import com.ehub.dto.UpdateVideoCompletionRequest;
import com.ehub.dto.VideoProgressResponse;
import com.ehub.entity.Enrollment;
import com.ehub.entity.EnrollmentStatus;
import com.ehub.entity.VideoProgress;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.VideoProgressMapper;
import com.ehub.repository.EnrollmentRepository;
import com.ehub.repository.VideoProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LearningService {

    private final CurrentLearnerProvider currentLearnerProvider;
    private final CourseSummaryProvider courseSummaryProvider;
    private final CourseVideoProvider courseVideoProvider;
    private final VideoPlaybackUrlProvider videoPlaybackUrlProvider;
    private final EnrollmentRepository enrollmentRepository;
    private final VideoProgressRepository videoProgressRepository;
    private final VideoProgressMapper videoProgressMapper;

    @Transactional(readOnly = true)
    public CourseLearningResponse getCourseLearning(UUID courseId) {
        LearnerContext learner = requireActiveLearner();
        requireCourse(courseId);
        requireActiveEnrollment(learner.getUserId(), courseId);

        List<CourseVideoInfo> videos = getAvailableVideos(courseId);
        Map<UUID, VideoProgress> progressByVideoId = getProgressByVideoId(
                learner.getUserId(), videos);
        CourseVideoInfo resumeVideo = chooseResumeVideo(videos, progressByVideoId);

        List<LearningVideoResponse> videoResponses = videos.stream()
                .map(video -> videoProgressMapper.toLearningVideoResponse(
                        video,
                        progressByVideoId.get(video.id()),
                        videoPlaybackUrlProvider.getPlaybackUrl(video)
                ))
                .toList();

        long completedCount = countCompleted(videos, progressByVideoId);
        return new CourseLearningResponse(
                courseId,
                videoResponses,
                resumeVideo == null ? null : resumeVideo.id(),
                resumeVideo == null
                        ? null
                        : getLastPosition(progressByVideoId.get(resumeVideo.id())),
                completedCount,
                videos.size(),
                calculateProgress(completedCount, videos.size())
        );
    }

    @Transactional
    public VideoProgressResponse updatePlaybackProgress(
            UUID courseVideoId,
            UpdatePlaybackProgressRequest request
    ) {
        LearnerContext learner = requireActiveLearner();
        CourseVideoInfo video = findAvailableVideo(courseVideoId);
        requireActiveEnrollment(learner.getUserId(), video.courseId());

        VideoProgress progress = findOrCreateProgress(learner.getUserId(), video.id());
        progress.setLastPositionSeconds(request.lastPositionSeconds());
        VideoProgress savedProgress = videoProgressRepository.saveAndFlush(progress);

        return toProgressResponse(learner.getUserId(), video, savedProgress);
    }

    @Transactional
    public VideoProgressResponse updateCompletion(
            UUID courseVideoId,
            UpdateVideoCompletionRequest request
    ) {
        LearnerContext learner = requireActiveLearner();
        CourseVideoInfo video = findAvailableVideo(courseVideoId);
        requireActiveEnrollment(learner.getUserId(), video.courseId());

        VideoProgress progress = findOrCreateProgress(learner.getUserId(), video.id());
        progress.setCompletedAt(Boolean.TRUE.equals(request.completed()) ? Instant.now() : null);
        VideoProgress savedProgress = videoProgressRepository.saveAndFlush(progress);

        return toProgressResponse(learner.getUserId(), video, savedProgress);
    }

    private VideoProgressResponse toProgressResponse(
            UUID userId,
            CourseVideoInfo updatedVideo,
            VideoProgress savedProgress
    ) {
        List<CourseVideoInfo> videos = getAvailableVideos(updatedVideo.courseId());
        Map<UUID, VideoProgress> progressByVideoId = getProgressByVideoId(userId, videos);
        long completedCount = countCompleted(videos, progressByVideoId);

        return new VideoProgressResponse(
                updatedVideo.courseId(),
                updatedVideo.id(),
                savedProgress.getLastPositionSeconds(),
                savedProgress.getCompletedAt() != null,
                savedProgress.getUpdatedAt(),
                completedCount,
                videos.size(),
                calculateProgress(completedCount, videos.size())
        );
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

    private CourseSummary requireCourse(UUID courseId) {
        return courseSummaryProvider.findById(courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
    }

    private void requireActiveEnrollment(UUID userId, UUID courseId) {
        Enrollment enrollment = enrollmentRepository.findByUserIdAndCourseId(userId, courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.LEARNING_ACCESS_DENIED));
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new BaseException(ErrorCode.LEARNING_ACCESS_DENIED);
        }
    }

    private List<CourseVideoInfo> getAvailableVideos(UUID courseId) {
        return courseVideoProvider.findPublishedByCourseId(courseId).stream()
                .sorted(Comparator.comparing(CourseVideoInfo::position))
                .toList();
    }

    private CourseVideoInfo findAvailableVideo(UUID courseVideoId) {
        return courseVideoProvider.findPublishedById(courseVideoId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND));
    }

    private Map<UUID, VideoProgress> getProgressByVideoId(
            UUID userId,
            List<CourseVideoInfo> videos
    ) {
        if (videos.isEmpty()) {
            return Map.of();
        }
        List<UUID> videoIds = videos.stream().map(CourseVideoInfo::id).toList();
        return videoProgressRepository.findByUserIdAndCourseVideoIdIn(userId, videoIds).stream()
                .collect(Collectors.toMap(VideoProgress::getCourseVideoId, Function.identity()));
    }

    private CourseVideoInfo chooseResumeVideo(
            List<CourseVideoInfo> videos,
            Map<UUID, VideoProgress> progressByVideoId
    ) {
        if (videos.isEmpty()) {
            return null;
        }

        Optional<CourseVideoInfo> lastWatched = videos.stream()
                .filter(video -> progressByVideoId.containsKey(video.id()))
                .max(Comparator.comparing(video -> {
                    Instant updatedAt = progressByVideoId.get(video.id()).getUpdatedAt();
                    return updatedAt == null ? Instant.MIN : updatedAt;
                }));
        if (lastWatched.isPresent()) {
            return lastWatched.get();
        }

        return videos.stream()
                .filter(video -> {
                    VideoProgress progress = progressByVideoId.get(video.id());
                    return progress == null || progress.getCompletedAt() == null;
                })
                .findFirst()
                .orElse(videos.get(videos.size() - 1));
    }

    private VideoProgress findOrCreateProgress(UUID userId, UUID courseVideoId) {
        return videoProgressRepository.findByUserIdAndCourseVideoId(userId, courseVideoId)
                .orElseGet(() -> VideoProgress.builder()
                        .userId(userId)
                        .courseVideoId(courseVideoId)
                        .lastPositionSeconds(0)
                        .build());
    }

    private long countCompleted(
            List<CourseVideoInfo> videos,
            Map<UUID, VideoProgress> progressByVideoId
    ) {
        return videos.stream()
                .map(video -> progressByVideoId.get(video.id()))
                .filter(progress -> progress != null && progress.getCompletedAt() != null)
                .count();
    }

    private Integer getLastPosition(VideoProgress progress) {
        return progress == null ? 0 : progress.getLastPositionSeconds();
    }

    private BigDecimal calculateProgress(long completedCount, long totalCount) {
        if (totalCount == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(completedCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP);
    }
}
