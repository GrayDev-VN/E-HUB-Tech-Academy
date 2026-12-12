package com.ehub.service;

import com.ehub.dto.CourseVideoInfo;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@Profile("local")
public class LocalMockCourseVideoProvider implements CourseVideoProvider {

    private static final UUID COURSE_ID =
            UUID.fromString("00000000-0000-4000-8000-000000000002");

    private static final List<CourseVideoInfo> VIDEOS = List.of(
            new CourseVideoInfo(
                    UUID.fromString("00000000-0000-4000-8000-000000000201"),
                    COURSE_ID,
                    "Video 1: Giới thiệu khóa học",
                    0
            ),
            new CourseVideoInfo(
                    UUID.fromString("00000000-0000-4000-8000-000000000202"),
                    COURSE_ID,
                    "Video 2: Kiến thức nền tảng",
                    1
            ),
            new CourseVideoInfo(
                    UUID.fromString("00000000-0000-4000-8000-000000000203"),
                    COURSE_ID,
                    "Video 3: Thực hành",
                    2
            ),
            new CourseVideoInfo(
                    UUID.fromString("00000000-0000-4000-8000-000000000204"),
                    COURSE_ID,
                    "Video 4: Tổng kết",
                    3
            )
    );

    @Override
    public List<CourseVideoInfo> findPublishedByCourseId(UUID courseId) {
        if (!COURSE_ID.equals(courseId)) {
            return List.of();
        }
        return VIDEOS;
    }

    @Override
    public Optional<CourseVideoInfo> findPublishedById(UUID courseVideoId) {
        return VIDEOS.stream()
                .filter(video -> video.id().equals(courseVideoId))
                .findFirst();
    }
}
