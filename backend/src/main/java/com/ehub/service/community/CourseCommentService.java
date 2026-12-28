package com.ehub.service.community;

import com.ehub.common.PageData;
import com.ehub.dto.community.CommentResponse;
import com.ehub.dto.community.CreateCommentRequest;
import com.ehub.dto.community.UpdateCommentRequest;
import com.ehub.entity.community.CourseComment;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.community.CommunityMapper;
import com.ehub.repository.community.CourseCommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseCommentService {

    private final CourseCommentRepository repository;
    private final CommunityMapper mapper;

    public PageData<CommentResponse> listRoots(UUID courseId, int page, int size) {
        Pageable pageable = pageable(page, size, Sort.Direction.DESC);
        requireCourse(courseId);
        return mapPage(repository
                .findByCourseIdAndParentIdIsNullAndDeletedAtIsNull(courseId, pageable));
    }

    public PageData<CommentResponse> listReplies(
            UUID courseId, UUID rootId, int page, int size) {
        Pageable pageable = pageable(page, size, Sort.Direction.ASC);
        requireCourse(courseId);
        CourseComment root = repository.findVisibleByIdAndCourseId(rootId, courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COMMENT_NOT_FOUND));
        if (root.getParentId() != null) {
            throw new BaseException(ErrorCode.INVALID_COMMENT_PARENT);
        }
        return mapPage(repository.findVisibleReplies(courseId, rootId, pageable));
    }

    @Transactional
    public CommentResponse create(UUID courseId, UUID actorId, CreateCommentRequest request) {
        requireCourse(courseId);
        var actor = requireParticipant(actorId, courseId);
        String content = validContent(request.content());
        if (request.parentId() != null) {
            repository.lockVisibleRoot(request.parentId(), courseId)
                    .orElseThrow(() -> new BaseException(ErrorCode.INVALID_COMMENT_PARENT));
        }
        CourseComment comment = CourseComment.builder()
                .courseId(courseId)
                .authorId(actor.getId())
                .parentId(request.parentId())
                .content(content)
                .build();
        comment = repository.saveAndFlush(comment);
        return mapper.toCommentResponse(comment, author(actor));
    }

    @Transactional
    public CommentResponse update(UUID courseId, UUID commentId, UUID actorId,
                                  UpdateCommentRequest request) {
        requireCourse(courseId);
        var actor = requireParticipant(actorId, courseId);
        CourseComment comment = visibleForUpdate(courseId, commentId);
        boolean own = actorId.equals(comment.getAuthorId());
        var writer = own ? actor : repository.findActor(comment.getAuthorId())
                .orElseThrow(() -> new BaseException(ErrorCode.COMMENT_AUTHOR_MISSING));
        if (!own && !("ADMIN".equals(actor.getRole()) && "LEARNER".equals(writer.getRole()))) {
            throw new BaseException(ErrorCode.COMMENT_ACCESS_DENIED);
        }
        comment.setModeratorId(own ? null : actorId);
        comment.setContent(validContent(request.content()));
        comment = repository.saveAndFlush(comment);
        return mapper.toCommentResponse(comment, author(writer));
    }

    @Transactional
    public void delete(UUID courseId, UUID commentId, UUID actorId) {
        requireCourse(courseId);
        var actor = requireParticipant(actorId, courseId);
        CourseComment comment = visibleForUpdate(courseId, commentId);
        requireOwner(comment, actor.getId());
        comment.setDeletedAt(Instant.now());
        repository.saveAndFlush(comment);
    }

    private CourseComment visibleForUpdate(UUID courseId, UUID commentId) {
        CourseComment snapshot = repository.findByIdAndCourseId(commentId, courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COMMENT_NOT_FOUND));
        if (snapshot.getParentId() == null) {
            return repository.lockVisibleRoot(commentId, courseId)
                    .orElseThrow(() -> new BaseException(ErrorCode.COMMENT_NOT_FOUND));
        }
        // Lock the root first in both reply creation and reply modification.
        repository.lockVisibleRoot(snapshot.getParentId(), courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COMMENT_NOT_FOUND));
        return repository.lockNotDeleted(commentId, courseId)
                .orElseThrow(() -> new BaseException(ErrorCode.COMMENT_NOT_FOUND));
    }

    private CourseCommentRepository.ActorView requireParticipant(UUID actorId, UUID courseId) {
        if (actorId == null) {
            throw new BaseException(ErrorCode.COMMENT_AUTH_REQUIRED);
        }
        var actor = repository.findActor(actorId)
                .orElseThrow(() -> new BaseException(ErrorCode.COMMENT_AUTH_REQUIRED));
        if (!"ACTIVE".equals(actor.getStatus())) {
            throw new BaseException(ErrorCode.COMMENT_ACCESS_DENIED);
        }
        if ("ADMIN".equals(actor.getRole())) {
            return actor;
        }
        if (!"LEARNER".equals(actor.getRole()) || !repository.hasActiveEnrollment(actorId, courseId)) {
            throw new BaseException(ErrorCode.COMMENT_ACCESS_DENIED);
        }
        return actor;
    }

    private void requireOwner(CourseComment comment, UUID actorId) {
        if (!actorId.equals(comment.getAuthorId())) {
            throw new BaseException(ErrorCode.COMMENT_ACCESS_DENIED);
        }
    }

    private void requireCourse(UUID courseId) {
        if (!repository.courseExists(courseId)) {
            throw new BaseException(ErrorCode.COURSE_NOT_FOUND);
        }
    }

    private String validContent(String value) {
        String content = value == null ? "" : value.trim();
        if (content.isBlank() || content.length() > 2000) {
            throw new BaseException(ErrorCode.COMMENT_CONTENT_INVALID);
        }
        return content;
    }

    private Pageable pageable(int page, int size, Sort.Direction direction) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BaseException(ErrorCode.INVALID_PAGINATION);
        }
        return PageRequest.of(page, size, Sort.by(direction, "createdAt", "id"));
    }

    private CommentResponse.Author author(CourseCommentRepository.AuthorView row) {
        return new CommentResponse.Author(row.getId(), row.getDisplayName(), row.getAvatarUrl(), row.getRole());
    }

    private PageData<CommentResponse> mapPage(Page<CourseComment> comments) {
        Set<UUID> ids = comments.getContent().stream()
                .map(CourseComment::getAuthorId).collect(Collectors.toSet());
        Map<UUID, CommentResponse.Author> authors = new HashMap<>();
        if (!ids.isEmpty()) {
            for (var row : repository.findAuthors(ids)) {
                authors.put(row.getId(), author(row));
            }
        }
        return PageData.from(comments.map(comment -> {
            var author = authors.get(comment.getAuthorId());
            if (author == null) {
                throw new BaseException(ErrorCode.COMMENT_AUTHOR_MISSING);
            }
            return mapper.toCommentResponse(comment, author);
        }));
    }
}
