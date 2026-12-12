package com.ehub.repository;

import com.ehub.entity.CourseVideo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseVideoRepository extends JpaRepository<CourseVideo, UUID> {

    Optional<CourseVideo> findByCourseIdAndPosition(UUID courseId, Integer position);

    List<CourseVideo> findByCourseIdInAndPosition(Collection<UUID> courseIds, int position);

    List<CourseVideo> findByCourseId(UUID courseId);
}
