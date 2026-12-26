package com.ehub.service.course;

import com.ehub.dto.course.CourseSummary;

import java.util.Optional;
import java.util.UUID;

public interface CourseSummaryProvider {
    Optional<CourseSummary> findById(UUID courseId);
}
