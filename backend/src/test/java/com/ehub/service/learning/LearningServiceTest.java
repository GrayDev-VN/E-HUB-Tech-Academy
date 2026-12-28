package com.ehub.service.learning;

import com.ehub.dto.course.CourseSummary;
import com.ehub.dto.course.CourseVideoInfo;
import com.ehub.dto.learning.MediaAccessResponse;
import com.ehub.dto.user.LearnerContext;
import com.ehub.entity.enrollment.Enrollment;
import com.ehub.entity.enrollment.EnrollmentStatus;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.ehub.service.course.CourseMediaService;
import com.ehub.service.course.CourseSummaryProvider;
import com.ehub.service.course.CourseVideoProvider;
import com.ehub.service.user.CurrentLearnerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningServiceTest {
    @Mock private CurrentLearnerProvider currentLearnerProvider;
    @Mock private CourseSummaryProvider courseSummaryProvider;
    @Mock private CourseVideoProvider courseVideoProvider;
    @Mock private VideoPlaybackUrlProvider videoPlaybackUrlProvider;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private CourseMediaService courseMediaService;
    @InjectMocks private LearningService service;

    @Test
    void enrolledLearnerGetsShortLivedSignedVideoUrl() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID videoId = UUID.randomUUID();
        CourseVideoInfo video = new CourseVideoInfo(videoId, courseId, "Giới thiệu", 1,
                "courses/java/intro.mp4");
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner(userId, "LEARNER"));
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(course(courseId)));
        when(enrollmentRepository.findByUserIdAndCourseId(userId, courseId))
                .thenReturn(Optional.of(Enrollment.builder().status(EnrollmentStatus.ACTIVE).build()));
        when(courseVideoProvider.findById(videoId)).thenReturn(Optional.of(video));
        when(videoPlaybackUrlProvider.getPlaybackUrl(video))
                .thenReturn(Optional.of("https://minio.example/signed-video"));

        Instant before = Instant.now();
        MediaAccessResponse response = service.getVideoAccess(courseId, videoId);
        Instant after = Instant.now();

        assertEquals("https://minio.example/signed-video", response.url());
        assertTrue(response.expiresAt().isAfter(before.plusSeconds(299)));
        assertTrue(response.expiresAt().isBefore(after.plusSeconds(301)));
        verify(videoPlaybackUrlProvider).getPlaybackUrl(video);
    }

    @Test
    void adminCanGetVideoWithoutEnrollment() {
        UUID adminId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID videoId = UUID.randomUUID();
        CourseVideoInfo video = new CourseVideoInfo(videoId, courseId, "Giới thiệu", 1,
                "courses/java/intro.mp4");
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner(adminId, "ADMIN"));
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(course(courseId)));
        when(courseVideoProvider.findById(videoId)).thenReturn(Optional.of(video));
        when(videoPlaybackUrlProvider.getPlaybackUrl(video)).thenReturn(Optional.of("https://signed"));

        MediaAccessResponse response = service.getVideoAccess(courseId, videoId);

        assertEquals("https://signed", response.url());
        verify(enrollmentRepository, never()).findByUserIdAndCourseId(any(), any());
    }

    @Test
    void learnerWithoutActiveEnrollmentCannotRequestVideoUrl() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner(userId, "LEARNER"));
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(course(courseId)));

        BaseException error = assertThrows(BaseException.class,
                () -> service.getVideoAccess(courseId, UUID.randomUUID()));

        assertEquals(ErrorCode.LEARNING_ACCESS_DENIED, error.getErrorCode());
        verify(courseVideoProvider, never()).findById(any());
        verify(videoPlaybackUrlProvider, never()).getPlaybackUrl(any());
    }

    @Test
    void videoFromDifferentCourseCannotBeAccessed() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID otherCourseId = UUID.randomUUID();
        UUID videoId = UUID.randomUUID();
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner(userId, "LEARNER"));
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(course(courseId)));
        when(enrollmentRepository.findByUserIdAndCourseId(userId, courseId))
                .thenReturn(Optional.of(Enrollment.builder().status(EnrollmentStatus.ACTIVE).build()));
        when(courseVideoProvider.findById(videoId)).thenReturn(Optional.of(
                new CourseVideoInfo(videoId, otherCourseId, "Khóa khác", 1, "other/video.mp4")));

        BaseException error = assertThrows(BaseException.class,
                () -> service.getVideoAccess(courseId, videoId));

        assertEquals(ErrorCode.COURSE_VIDEO_NOT_FOUND, error.getErrorCode());
        verify(videoPlaybackUrlProvider, never()).getPlaybackUrl(any());
    }

    private static LearnerContext learner(UUID userId, String role) {
        return LearnerContext.builder().userId(userId).role(role).status("ACTIVE").build();
    }

    private static CourseSummary course(UUID courseId) {
        return CourseSummary.builder().id(courseId).title("Java Backend").build();
    }
}
