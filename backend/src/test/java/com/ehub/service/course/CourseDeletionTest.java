package com.ehub.service.course;

import com.ehub.service.media.MediaStorageService;
import com.ehub.entity.course.Course;
import com.ehub.entity.course.CourseVideo;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.course.CourseMapper;
import com.ehub.repository.category.CategoryRepository;
import com.ehub.repository.course.CourseRepository;
import com.ehub.repository.course.CourseVideoRepository;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.ehub.service.course.CourseServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.ehub.repository.course.CourseAttachmentRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseDeletionTest {
    @Mock CourseRepository courseRepository;
    @Mock CourseVideoRepository courseVideoRepository;
    @Mock CourseAttachmentRepository courseAttachmentRepository; // CourseServiceImpl.delete xóa cả PDF
    @Mock EnrollmentRepository enrollmentRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock CourseMapper courseMapper;
    @Mock MediaStorageService mediaStorageService;
    @Mock TransactionTemplate transactionTemplate;
    @InjectMocks CourseServiceImpl service;

    @Test
    void enrollmentBlocksDeletionBeforeTouchingVideoOrStorage() {
        UUID id = UUID.randomUUID();
        Course course = Course.builder().id(id).build();
        when(courseRepository.lockById(id)).thenReturn(Optional.of(course));
        when(enrollmentRepository.existsByCourseId(id)).thenReturn(true);

        BaseException error = assertThrows(BaseException.class, () -> service.delete(id));

        assertEquals(ErrorCode.COURSE_IN_USE, error.getErrorCode());
        verify(courseRepository, never()).delete(any(Course.class));
        verify(courseRepository, never()).flush();
        verifyNoInteractions(courseVideoRepository, mediaStorageService);
    }

    @Test
    void missingCourseReturnsNotFoundBeforeCheckingEnrollment() {
        UUID id = UUID.randomUUID();
        when(courseRepository.lockById(id)).thenReturn(Optional.empty());

        BaseException error = assertThrows(BaseException.class, () -> service.delete(id));

        assertEquals(ErrorCode.COURSE_NOT_FOUND, error.getErrorCode());
        verifyNoInteractions(enrollmentRepository, courseVideoRepository, mediaStorageService);
    }

    @Test
    void storageCleanupWaitsUntilDatabaseCommit() {
        UUID id = UUID.randomUUID();
        Course course = Course.builder().id(id).thumbnailObjectKey("thumbnail-key").build();
        CourseVideo video = CourseVideo.builder().objectKey("video-key").build();
        when(courseRepository.lockById(id)).thenReturn(Optional.of(course));
        when(courseVideoRepository.findByCourseId(id)).thenReturn(List.of(video));

        TransactionSynchronizationManager.initSynchronization();
        try {
            service.delete(id);

            verify(courseVideoRepository).deleteAll(List.of(video));
            verify(courseRepository).delete(course);
            verify(courseRepository).flush();
            verifyNoInteractions(mediaStorageService);
            var callbacks = TransactionSynchronizationManager.getSynchronizations();
            assertEquals(1, callbacks.size());
            callbacks.forEach(callback -> callback.afterCommit());
            verify(mediaStorageService).deleteQuietly("video-key");
            verify(mediaStorageService).deleteQuietly("thumbnail-key");
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void databaseConstraintFailureNeverDeletesStoredFiles() {
        UUID id = UUID.randomUUID();
        Course course = Course.builder().id(id).build();
        when(courseRepository.lockById(id)).thenReturn(Optional.of(course));
        when(courseVideoRepository.findByCourseId(id)).thenReturn(List.of());
        doThrow(new DataIntegrityViolationException("foreign key"))
                .when(courseRepository).flush();

        BaseException error = assertThrows(BaseException.class, () -> service.delete(id));

        assertEquals(ErrorCode.COURSE_IN_USE, error.getErrorCode());
        verifyNoInteractions(mediaStorageService);
    }
}
