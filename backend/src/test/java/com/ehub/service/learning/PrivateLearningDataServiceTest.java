package com.ehub.service.learning;

import com.ehub.dto.course.CourseSummary;
import com.ehub.dto.course.CourseVideoInfo;
import com.ehub.dto.learning.NoteResponse;
import com.ehub.dto.user.LearnerContext;
import com.ehub.entity.course.CourseAttachment;
import com.ehub.entity.enrollment.Enrollment;
import com.ehub.entity.enrollment.EnrollmentStatus;
import com.ehub.entity.learning.Note;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.learning.CourseReviewMapper;
import com.ehub.mapper.learning.NoteMapper;
import com.ehub.repository.course.CourseAttachmentRepository;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.ehub.repository.learning.CourseReviewRepository;
import com.ehub.repository.learning.NoteRepository;
import com.ehub.service.course.CourseSummaryProvider;
import com.ehub.service.course.CourseVideoProvider;
import com.ehub.service.media.MediaStorageService;
import com.ehub.service.user.CurrentLearnerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrivateLearningDataServiceTest {
    @Mock private CurrentLearnerProvider currentLearnerProvider;
    @Mock private CourseSummaryProvider courseSummaryProvider;
    @Mock private CourseVideoProvider courseVideoProvider;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private NoteRepository noteRepository;
    @Mock private CourseReviewRepository reviewRepository;
    @Mock private CourseAttachmentRepository attachmentRepository;
    @Mock private MediaStorageService mediaStorage;
    @Mock private NoteMapper noteMapper;
    @Mock private CourseReviewMapper reviewMapper;
    @InjectMocks private PrivateLearningDataService service;

    @Test
    void enrolledLearnerGetsShortLivedSignedAttachmentUrl() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        LearnerContext learner = LearnerContext.builder()
                .userId(userId).role("LEARNER").status("ACTIVE").build();
        CourseSummary course = CourseSummary.builder().id(courseId).title("Spring").type("FREE")
                .price(BigDecimal.ZERO).build();
        CourseAttachment attachment = CourseAttachment.builder()
                .id(attachmentId).objectKey("courses/spring/guide.pdf").build();
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner);
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(course));
        when(enrollmentRepository.findByUserIdAndCourseId(userId, courseId))
                .thenReturn(Optional.of(Enrollment.builder().status(EnrollmentStatus.ACTIVE).build()));
        when(attachmentRepository.findByIdAndCourseId(attachmentId, courseId)).thenReturn(Optional.of(attachment));
        when(mediaStorage.presignedGetUrl("courses/spring/guide.pdf", 300))
                .thenReturn("https://minio.example/signed-guide");

        Instant before = Instant.now();
        var response = service.getAttachmentAccess(courseId, attachmentId);
        Instant after = Instant.now();

        assertEquals("https://minio.example/signed-guide", response.url());
        assertTrue(response.expiresAt().isAfter(before.plusSeconds(299)));
        assertTrue(response.expiresAt().isBefore(after.plusSeconds(301)));
        verify(mediaStorage).presignedGetUrl("courses/spring/guide.pdf", 300);
    }

    @Test
    void learnerWithoutEnrollmentCannotRequestAttachmentUrl() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        LearnerContext learner = LearnerContext.builder()
                .userId(userId).role("LEARNER").status("ACTIVE").build();
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner);
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(
                CourseSummary.builder().id(courseId).title("Spring").build()));

        BaseException error = assertThrows(BaseException.class,
                () -> service.getAttachmentAccess(courseId, UUID.randomUUID()));

        assertEquals(ErrorCode.LEARNING_ACCESS_DENIED, error.getErrorCode());
        verify(attachmentRepository, never()).findByIdAndCourseId(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
        verify(mediaStorage, never()).presignedGetUrl(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void attachmentFromDifferentCourseIsNotExposed() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID attachmentId = UUID.randomUUID();
        LearnerContext learner = LearnerContext.builder()
                .userId(userId).role("LEARNER").status("ACTIVE").build();
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner);
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(
                CourseSummary.builder().id(courseId).title("Spring").build()));
        when(enrollmentRepository.findByUserIdAndCourseId(userId, courseId))
                .thenReturn(Optional.of(Enrollment.builder().status(EnrollmentStatus.ACTIVE).build()));
        when(attachmentRepository.findByIdAndCourseId(attachmentId, courseId)).thenReturn(Optional.empty());

        BaseException error = assertThrows(BaseException.class,
                () -> service.getAttachmentAccess(courseId, attachmentId));

        assertEquals(ErrorCode.ATTACHMENT_NOT_FOUND, error.getErrorCode());
        verify(mediaStorage, never()).presignedGetUrl(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void courseNotesArePagedAndOnlyIncludeTheCurrentLearnerNotes() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID videoId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        LearnerContext learner = LearnerContext.builder()
                .userId(userId).role("LEARNER").status("ACTIVE").build();
        Note note = Note.builder().id(noteId).userId(userId).courseVideoId(videoId)
                .timestampSeconds(15).content("Ghi chú riêng").build();
        NoteResponse response = new NoteResponse(noteId, videoId, 15, "Ghi chú riêng", null, null);
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner);
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(
                CourseSummary.builder().id(courseId).title("Spring").build()));
        when(enrollmentRepository.findByUserIdAndCourseId(userId, courseId))
                .thenReturn(Optional.of(Enrollment.builder().status(EnrollmentStatus.ACTIVE).build()));
        when(courseVideoProvider.findByCourseId(courseId)).thenReturn(List.of(
                new CourseVideoInfo(videoId, courseId, "Video 1", 1, "courses/spring/1.mp4")));
        when(noteRepository.findByUserIdAndCourseVideoIdIn(org.mockito.ArgumentMatchers.eq(userId),
                org.mockito.ArgumentMatchers.eq(List.of(videoId)), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(note), invocation.getArgument(2), 1));
        when(noteMapper.toResponse(note)).thenReturn(response);

        var result = service.listCourseNotes(courseId, null, 0, 20);

        assertEquals(List.of(response), result.items());
        assertEquals(0, result.page());
        assertEquals(20, result.size());
        verify(noteRepository).findByUserIdAndCourseVideoIdIn(userId, List.of(videoId),
                PageRequest.of(0, 20, org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.ASC, "timestampSeconds", "createdAt", "id")));
    }

    @Test
    void creatingCourseNoteRejectsVideoFromAnotherCourse() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID videoId = UUID.randomUUID();
        LearnerContext learner = LearnerContext.builder()
                .userId(userId).role("LEARNER").status("ACTIVE").build();
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner);
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(
                CourseSummary.builder().id(courseId).title("Spring").build()));
        when(enrollmentRepository.findByUserIdAndCourseId(userId, courseId))
                .thenReturn(Optional.of(Enrollment.builder().status(EnrollmentStatus.ACTIVE).build()));
        when(courseVideoProvider.findById(videoId)).thenReturn(Optional.of(
                new CourseVideoInfo(videoId, UUID.randomUUID(), "Khóa khác", 1, "other/video.mp4")));

        BaseException error = assertThrows(BaseException.class,
                () -> service.createCourseNote(courseId, videoId, new com.ehub.dto.learning.NoteRequest(1, "Nội dung")));

        assertEquals(ErrorCode.COURSE_VIDEO_NOT_FOUND, error.getErrorCode());
        verify(noteRepository, never()).saveAndFlush(org.mockito.ArgumentMatchers.any(Note.class));
    }

    @Test
    void cannotUpdateOwnNoteThroughAnotherCourseId() {
        UUID userId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID videoId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        LearnerContext learner = LearnerContext.builder()
                .userId(userId).role("LEARNER").status("ACTIVE").build();
        Note note = Note.builder().id(noteId).userId(userId).courseVideoId(videoId)
                .timestampSeconds(1).content("Original").build();
        when(currentLearnerProvider.getCurrentLearner()).thenReturn(learner);
        when(courseSummaryProvider.findById(courseId)).thenReturn(Optional.of(
                CourseSummary.builder().id(courseId).title("Spring").build()));
        when(enrollmentRepository.findByUserIdAndCourseId(userId, courseId))
                .thenReturn(Optional.of(Enrollment.builder().status(EnrollmentStatus.ACTIVE).build()));
        when(noteRepository.findByIdAndUserId(noteId, userId)).thenReturn(Optional.of(note));
        when(courseVideoProvider.findById(videoId)).thenReturn(Optional.of(
                new CourseVideoInfo(videoId, UUID.randomUUID(), "Khóa khác", 1, "other/video.mp4")));

        BaseException error = assertThrows(BaseException.class, () -> service.updateCourseNote(courseId, noteId,
                new com.ehub.dto.learning.UpdateNoteRequest(null, "Đã sửa")));

        assertEquals(ErrorCode.NOTE_NOT_FOUND, error.getErrorCode());
        assertEquals("Original", note.getContent());
        verify(noteRepository, never()).saveAndFlush(note);
    }
}
