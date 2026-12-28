package com.ehub.service.course;

import com.ehub.dto.course.CourseVideoInfo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseVideoProvider {

    List<CourseVideoInfo> findByCourseId(UUID courseId);

    Optional<CourseVideoInfo> findById(UUID courseVideoId);

    Optional<CourseVideoInfo> findFirstInCourse(UUID courseId);
}
