package com.ehub.repository.course;

import com.ehub.entity.course.CourseAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseAttachmentRepository extends JpaRepository<CourseAttachment, UUID> {

    Optional<CourseAttachment> findByIdAndCourseId(UUID id, UUID courseId);   // Chặn xóa nhầm file của course khác

    List<CourseAttachment> findByCourseId(UUID courseId);                     // Dùng khi xóa course

    List<CourseAttachment> findByCourseIdOrderByCreatedAtAscIdAsc(UUID courseId);
}
