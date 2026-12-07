package com.ehub.service.impl;

import com.ehub.dto.CourseSummary;
import com.ehub.mapper.CourseMapper;
import com.ehub.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ehub.service.CourseSummaryProvider;

import java.util.Optional;
import java.util.UUID;

@Service
@Primary
@RequiredArgsConstructor
public class CourseSummaryProviderImpl implements CourseSummaryProvider {

    private final CourseRepository courseRepository;
    private final CourseMapper courseMapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<CourseSummary> findById(UUID courseId) {
        if (courseId == null) {
            return Optional.empty();
        }
        return courseRepository.findById(courseId)
                .map(courseMapper::toSummary);
    }
}
