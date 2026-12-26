package com.ehub.service.course;

import com.ehub.dto.course.CourseSummary;
import com.ehub.mapper.course.CourseMapper;
import com.ehub.repository.course.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ehub.service.course.CourseSummaryProvider;

import java.util.Optional;
import java.util.UUID;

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
}
