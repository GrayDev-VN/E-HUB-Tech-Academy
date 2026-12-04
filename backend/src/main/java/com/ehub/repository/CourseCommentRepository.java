package com.ehub.repository;

import com.ehub.entity.CourseComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CourseCommentRepository
        extends JpaRepository<CourseComment, UUID> {

    // Danh sách bình luận gốc chưa bị xóa
    Page<CourseComment>
    findByCourseIdAndParentIdIsNullAndDeletedAtIsNull(
            UUID courseId,
            Pageable pageable
    );

    // Danh sách trả lời: cả reply và bình luận gốc phải chưa bị xóa
    @Query("""
            SELECT c
            FROM CourseComment c
            WHERE c.courseId = :courseId
              AND c.parentId = :parentId
              AND c.deletedAt IS NULL
              AND EXISTS (
                  SELECT p.id
                  FROM CourseComment p
                  WHERE p.id = c.parentId
                    AND p.courseId = c.courseId
                    AND p.parentId IS NULL
                    AND p.deletedAt IS NULL
              )
            """)
    Page<CourseComment> findVisibleReplies(
            @Param("courseId") UUID courseId,
            @Param("parentId") UUID parentId,
            Pageable pageable
    );

    // Lấy một comment còn hiển thị và thuộc đúng khóa học.
    @Query("""
            SELECT c
            FROM CourseComment c
            WHERE c.id = :commentId
              AND c.courseId = :courseId
              AND c.deletedAt IS NULL
              AND (
                  c.parentId IS NULL
                  OR EXISTS (
                      SELECT p.id
                      FROM CourseComment p
                      WHERE p.id = c.parentId
                        AND p.courseId = c.courseId
                        AND p.parentId IS NULL
                        AND p.deletedAt IS NULL
                  )
              )
            """)
    Optional<CourseComment> findVisibleByIdAndCourseId(
            @Param("commentId") UUID commentId,
            @Param("courseId") UUID courseId
    );
}