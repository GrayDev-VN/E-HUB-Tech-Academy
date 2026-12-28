package com.ehub.repository.community;

import com.ehub.entity.community.CourseComment;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseCommentRepository extends JpaRepository<CourseComment, UUID> {

    Page<CourseComment> findByCourseIdAndParentIdIsNullAndDeletedAtIsNull(
            UUID courseId, Pageable pageable);

    Optional<CourseComment> findByIdAndCourseId(UUID commentId, UUID courseId);

    @Query("""
            SELECT c FROM CourseComment c
            WHERE c.courseId = :courseId AND c.parentId = :parentId
              AND c.deletedAt IS NULL
              AND EXISTS (
                  SELECT p.id FROM CourseComment p
                  WHERE p.id = c.parentId AND p.courseId = c.courseId
                    AND p.parentId IS NULL AND p.deletedAt IS NULL
              )
            """)
    Page<CourseComment> findVisibleReplies(
            @Param("courseId") UUID courseId,
            @Param("parentId") UUID parentId,
            Pageable pageable);

    @Query("""
            SELECT c FROM CourseComment c
            WHERE c.id = :commentId AND c.courseId = :courseId
              AND c.deletedAt IS NULL
              AND (c.parentId IS NULL OR EXISTS (
                  SELECT p.id FROM CourseComment p
                  WHERE p.id = c.parentId AND p.courseId = c.courseId
                    AND p.parentId IS NULL AND p.deletedAt IS NULL
              ))
            """)
    Optional<CourseComment> findVisibleByIdAndCourseId(
            @Param("commentId") UUID commentId,
            @Param("courseId") UUID courseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM CourseComment c
            WHERE c.id = :commentId AND c.courseId = :courseId
              AND c.parentId IS NULL AND c.deletedAt IS NULL
            """)
    Optional<CourseComment> lockVisibleRoot(
            @Param("commentId") UUID commentId,
            @Param("courseId") UUID courseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM CourseComment c
            WHERE c.id = :commentId AND c.courseId = :courseId
              AND c.deletedAt IS NULL
            """)
    Optional<CourseComment> lockNotDeleted(
            @Param("commentId") UUID commentId,
            @Param("courseId") UUID courseId);

    // Read projections from the shared tables; no duplicate User/Course entities.
    @Query(value = "SELECT EXISTS (SELECT 1 FROM courses WHERE id = :courseId)",
            nativeQuery = true)
    boolean courseExists(@Param("courseId") UUID courseId);

    @Query(value = """
            SELECT id AS "id", display_name AS "displayName", avatar_url AS "avatarUrl", role AS "role"
            FROM users WHERE id IN (:ids)
            """, nativeQuery = true)
    List<AuthorView> findAuthors(@Param("ids") Collection<UUID> ids);

    @Query(value = """
            SELECT id AS "id", display_name AS "displayName", avatar_url AS "avatarUrl",
                   role AS "role", status AS "status"
            FROM users WHERE id = :userId
            """, nativeQuery = true)
    Optional<ActorView> findActor(@Param("userId") UUID userId);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1 FROM enrollments
                WHERE user_id = :userId AND course_id = :courseId AND status = 'ACTIVE'
                  AND source IN ('FREE', 'PURCHASE')
            )
            """, nativeQuery = true)
    boolean hasActiveEnrollment(@Param("userId") UUID userId,
                                @Param("courseId") UUID courseId);

    interface AuthorView {
        UUID getId();
        String getDisplayName();
        String getAvatarUrl();
        String getRole();
    }

    interface ActorView extends AuthorView {
        String getStatus();
    }
}
