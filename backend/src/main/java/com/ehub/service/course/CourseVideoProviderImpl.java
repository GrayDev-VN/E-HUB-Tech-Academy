package com.ehub.service.course;

import com.ehub.dto.course.CourseVideoInfo;
import com.ehub.entity.course.CourseVideo;
import com.ehub.repository.course.CourseVideoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CourseVideoProviderImpl implements CourseVideoProvider {
    private final CourseVideoRepository videos;

    @Override
    public List<CourseVideoInfo> findByCourseId(UUID courseId) {
        return videos.findByCourseId(courseId).stream().map(this::toInfo).toList();
    }

    @Override
    public Optional<CourseVideoInfo> findById(UUID courseVideoId) {
        return videos.findById(courseVideoId).map(this::toInfo);
    }

    @Override
    public Optional<CourseVideoInfo> findFirstInCourse(UUID courseId) {
        return videos.findFirstByCourseIdOrderByPositionAsc(courseId).map(this::toInfo);
    }

    private CourseVideoInfo toInfo(CourseVideo video) {
        return new CourseVideoInfo(video.getId(), video.getCourse().getId(), video.getTitle(),
                video.getPosition(), video.getObjectKey());
    }
}
