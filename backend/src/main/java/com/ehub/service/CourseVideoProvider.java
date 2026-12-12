package com.ehub.service;

import com.ehub.dto.CourseVideoInfo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseVideoProvider {

    List<CourseVideoInfo> findPublishedByCourseId(UUID courseId);

    Optional<CourseVideoInfo> findPublishedById(UUID courseVideoId);
}
