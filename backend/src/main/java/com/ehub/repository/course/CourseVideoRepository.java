package com.ehub.repository.course;

import com.ehub.entity.course.CourseVideo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseVideoRepository extends JpaRepository<CourseVideo, UUID> {

    Optional<CourseVideo> findByCourseIdAndPosition(UUID courseId, Integer position);

    List<CourseVideo> findByCourseIdInAndPosition(Collection<UUID> courseIds, int position);

    List<CourseVideo> findByCourseId(UUID courseId);

    List<CourseVideo> findByCourseIdOrderByPositionAsc(UUID courseId);

    Optional<CourseVideo> findFirstByCourseIdOrderByPositionAsc(UUID courseId);

    Optional<CourseVideo> findTopByCourseIdOrderByPositionDesc(UUID courseId);
}
