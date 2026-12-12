package com.ehub.service;

import com.ehub.dto.CourseSummary;

import java.util.Optional;
import java.util.UUID;

public interface CourseSummaryProvider {
    Optional<CourseSummary> findById(UUID courseId);
}
