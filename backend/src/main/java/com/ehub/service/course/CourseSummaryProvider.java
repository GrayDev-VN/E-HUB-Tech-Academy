package com.ehub.service.course;

import com.ehub.dto.course.CourseSummary;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface CourseSummaryProvider {
    Optional<CourseSummary> findById(UUID courseId);

    Optional<CourseSummary> lockForEnrollment(UUID courseId);

    Map<UUID, CourseSummary> findByIds(Collection<UUID> courseIds);
}
