package com.ehub.service.learning;

import com.ehub.common.PageData;
import com.ehub.dto.learning.CourseReviewRequest;
import com.ehub.dto.learning.CourseReviewResponse;
import com.ehub.dto.learning.MediaAccessResponse;
import com.ehub.dto.learning.NoteRequest;
import com.ehub.dto.learning.NoteResponse;
import com.ehub.dto.learning.UpdateNoteRequest;
import com.ehub.dto.user.LearnerContext;
import com.ehub.entity.course.CourseAttachment;
import com.ehub.entity.enrollment.EnrollmentStatus;
import com.ehub.entity.learning.CourseReview;
import com.ehub.entity.learning.Note;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.learning.CourseReviewMapper;
import com.ehub.mapper.learning.NoteMapper;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.ehub.repository.course.CourseAttachmentRepository;
import com.ehub.repository.learning.CourseReviewRepository;
import com.ehub.repository.learning.NoteRepository;
import com.ehub.service.course.CourseSummaryProvider;
import com.ehub.service.course.CourseVideoProvider;
import com.ehub.service.media.MediaStorageService;
import com.ehub.service.user.CurrentLearnerProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrivateLearningDataService {
    private static final Duration MEDIA_ACCESS_TTL = Duration.ofMinutes(5);

    private final CurrentLearnerProvider currentLearnerProvider;
    private final CourseSummaryProvider courseSummaryProvider;
    private final CourseVideoProvider courseVideoProvider;
    private final EnrollmentRepository enrollmentRepository;
    private final NoteRepository noteRepository;
    private final CourseReviewRepository reviewRepository;
    private final CourseAttachmentRepository attachmentRepository;
    private final MediaStorageService mediaStorage;
    private final NoteMapper noteMapper;
    private final CourseReviewMapper reviewMapper;

    @Transactional(readOnly = true)
    public PageData<NoteResponse> listCourseNotes(UUID courseId, UUID courseVideoId, int page, int size) {
        LearnerContext learner = requireLearner();
        requireCourseAccess(learner, courseId);
        Pageable pageable = notePage(page, size);

        List<UUID> videoIds = courseVideoProvider.findByCourseId(courseId).stream()
                .map(video -> video.id())
                .filter(id -> courseVideoId == null || courseVideoId.equals(id))
                .toList();
        if (courseVideoId != null && videoIds.isEmpty()) {
            throw new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND);
        }
        if (videoIds.isEmpty()) return PageData.from(Page.empty(pageable));

        return PageData.from(noteRepository.findByUserIdAndCourseVideoIdIn(
                learner.getUserId(), videoIds, pageable).map(noteMapper::toResponse));
    }

    @Transactional
    public NoteResponse createCourseNote(UUID courseId, UUID courseVideoId, NoteRequest request) {
        LearnerContext learner = requireLearner();
        requireCourseAccess(learner, courseId);
        var candidate = courseVideoId == null ? courseVideoProvider.findFirstInCourse(courseId)
                : courseVideoProvider.findById(courseVideoId);
        var video = candidate
                .filter(item -> item.courseId().equals(courseId))
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND));
        Note note = Note.builder().userId(learner.getUserId()).courseVideoId(video.id())
                .timestampSeconds(request.timestampSeconds()).content(request.content()).build();
        return noteMapper.toResponse(noteRepository.saveAndFlush(note));
    }

    @Transactional
    public NoteResponse updateCourseNote(UUID courseId, UUID noteId, UpdateNoteRequest request) {
        LearnerContext learner = requireLearner();
        requireCourseAccess(learner, courseId);
        if (request.timestampSeconds() == null && request.content() == null
                || request.content() != null && request.content().isBlank()) {
            throw new BaseException(ErrorCode.VALIDATION_FAILED);
        }

        Note note = noteRepository.findByIdAndUserId(noteId, learner.getUserId())
                .orElseThrow(() -> new BaseException(ErrorCode.NOTE_NOT_FOUND));
        courseVideoProvider.findById(note.getCourseVideoId())
                .filter(video -> video.courseId().equals(courseId))
                .orElseThrow(() -> new BaseException(ErrorCode.NOTE_NOT_FOUND));
        if (request.timestampSeconds() != null) note.setTimestampSeconds(request.timestampSeconds());
        if (request.content() != null) note.setContent(request.content());
        return noteMapper.toResponse(noteRepository.saveAndFlush(note));
    }

    @Transactional
    public void deleteCourseNote(UUID courseId, UUID noteId) {
        LearnerContext learner = requireLearner();
        requireCourseAccess(learner, courseId);
        Note note = noteRepository.findByIdAndUserId(noteId, learner.getUserId())
                .orElseThrow(() -> new BaseException(ErrorCode.NOTE_NOT_FOUND));
        courseVideoProvider.findById(note.getCourseVideoId())
                .filter(video -> video.courseId().equals(courseId))
                .orElseThrow(() -> new BaseException(ErrorCode.NOTE_NOT_FOUND));
        noteRepository.delete(note);
    }

    @Transactional(readOnly = true)
    public MediaAccessResponse getAttachmentAccess(UUID courseId, UUID attachmentId) {
        LearnerContext learner = requireMediaViewer();
        requireCourseAccess(learner, courseId);
        CourseAttachment attachment = attachmentRepository.findByIdAndCourseId(attachmentId, courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.ATTACHMENT_NOT_FOUND));
        Instant expiresAt = Instant.now().plus(MEDIA_ACCESS_TTL);
        String url = mediaStorage.presignedGetUrl(attachment.getObjectKey(), Math.toIntExact(MEDIA_ACCESS_TTL.toSeconds()));
        return new MediaAccessResponse(url, expiresAt);
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listNotes(UUID videoId) {
        LearnerContext learner = requireLearner();
        var video = courseVideoProvider.findById(videoId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND));
        requireCourseAccess(learner, video.courseId());
        return noteRepository.findByUserIdAndCourseVideoIdOrderByTimestampSecondsAscCreatedAtAsc(
                learner.getUserId(), videoId).stream().map(noteMapper::toResponse).toList();
    }

    @Transactional
    public NoteResponse createNote(UUID videoId, NoteRequest request) {
        LearnerContext learner = requireLearner();
        var video = courseVideoProvider.findById(videoId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND));
        requireCourseAccess(learner, video.courseId());
        Note note = Note.builder().userId(learner.getUserId()).courseVideoId(videoId)
                .timestampSeconds(request.timestampSeconds()).content(request.content()).build();
        return noteMapper.toResponse(noteRepository.saveAndFlush(note));
    }

    @Transactional
    public NoteResponse updateNote(UUID videoId, UUID noteId, NoteRequest request) {
        LearnerContext learner = requireLearner();
        var video = courseVideoProvider.findById(videoId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND));
        requireCourseAccess(learner, video.courseId());
        Note note = noteRepository.findByIdAndUserIdAndCourseVideoId(noteId, learner.getUserId(), videoId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOTE_NOT_FOUND));
        note.setTimestampSeconds(request.timestampSeconds());
        note.setContent(request.content());
        return noteMapper.toResponse(noteRepository.saveAndFlush(note));
    }

    @Transactional
    public void deleteNote(UUID videoId, UUID noteId) {
        LearnerContext learner = requireLearner();
        var video = courseVideoProvider.findById(videoId)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_VIDEO_NOT_FOUND));
        requireCourseAccess(learner, video.courseId());
        Note note = noteRepository.findByIdAndUserIdAndCourseVideoId(noteId, learner.getUserId(), videoId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOTE_NOT_FOUND));
        noteRepository.delete(note);
    }

    @Transactional(readOnly = true)
    public CourseReviewResponse getReview(UUID courseId) {
        LearnerContext learner = requireLearner();
        requireCourseAccess(learner, courseId);
        return reviewRepository.findByUserIdAndCourseId(learner.getUserId(), courseId)
                .map(reviewMapper::toResponse)
                .orElseThrow(() -> new BaseException(ErrorCode.REVIEW_NOT_FOUND));
    }

    @Transactional
    public CourseReviewResponse saveReview(UUID courseId, CourseReviewRequest request) {
        LearnerContext learner = requireLearner();
        lockReviewEnrollment(learner, courseId);
        CourseReview review = reviewRepository.findByUserIdAndCourseId(learner.getUserId(), courseId)
                .orElseGet(() -> CourseReview.builder().userId(learner.getUserId()).courseId(courseId).build());
        review.setRating(request.rating());
        review.setContent(request.content());
        return reviewMapper.toResponse(reviewRepository.saveAndFlush(review));
    }

    @Transactional
    public void deleteReview(UUID courseId) {
        LearnerContext learner = requireLearner();
        lockReviewEnrollment(learner, courseId);
        reviewRepository.findByUserIdAndCourseId(learner.getUserId(), courseId)
                .ifPresent(reviewRepository::delete);
    }

    private LearnerContext requireLearner() {
        LearnerContext learner = requireMediaViewer();
        if (!"LEARNER".equals(learner.getRole())) {
            throw new BaseException(ErrorCode.LEARNER_ACCESS_DENIED);
        }
        return learner;
    }

    private LearnerContext requireMediaViewer() {
        LearnerContext learner = currentLearnerProvider.getCurrentLearner();
        if (learner == null || learner.getUserId() == null
                || (!"LEARNER".equals(learner.getRole()) && !"ADMIN".equals(learner.getRole()))
                || !"ACTIVE".equals(learner.getStatus())) {
            throw new BaseException(ErrorCode.LEARNER_ACCESS_DENIED);
        }
        return learner;
    }

    private void requireCourseAccess(LearnerContext learner, UUID courseId) {
        requireCourse(courseId);
        if ("ADMIN".equals(learner.getRole())) return;
        enrollmentRepository.findByUserIdAndCourseId(learner.getUserId(), courseId)
                .filter(item -> item.getStatus() == EnrollmentStatus.ACTIVE)
                .orElseThrow(() -> new BaseException(ErrorCode.LEARNING_ACCESS_DENIED));
    }

    private void lockReviewEnrollment(LearnerContext learner, UUID courseId) {
        requireCourse(courseId);
        // Lock the existing enrollment even when the first review does not exist yet.
        enrollmentRepository.lockByUserIdAndCourseId(learner.getUserId(), courseId)
                .filter(item -> item.getStatus() == EnrollmentStatus.ACTIVE)
                .orElseThrow(() -> new BaseException(ErrorCode.LEARNING_ACCESS_DENIED));
    }

    private void requireCourse(UUID courseId) {
        if (courseSummaryProvider.findById(courseId).isEmpty()) {
            throw new BaseException(ErrorCode.COURSE_NOT_FOUND);
        }
    }

    private Pageable notePage(int page, int size) {
        if (page < 0 || size < 1) throw new BaseException(ErrorCode.INVALID_PAGINATION);
        return PageRequest.of(page, Math.min(size, 100),
                Sort.by(Sort.Direction.ASC, "timestampSeconds", "createdAt", "id"));
    }
}
