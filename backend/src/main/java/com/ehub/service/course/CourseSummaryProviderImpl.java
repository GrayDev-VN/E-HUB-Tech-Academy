package com.ehub.service.course;

import com.ehub.dto.course.CourseSummary;
import com.ehub.mapper.course.CourseMapper;
import com.ehub.repository.course.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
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

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<CourseSummary> lockForEnrollment(UUID courseId) {
        return courseRepository.lockForEnrollment(courseId).map(courseMapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, CourseSummary> findByIds(Collection<UUID> courseIds) {
        if (courseIds.isEmpty()) return Map.of();
        return courseRepository.findAllById(courseIds).stream()
                .map(courseMapper::toSummary)
                .collect(Collectors.toMap(CourseSummary::getId, Function.identity()));
    }
}
