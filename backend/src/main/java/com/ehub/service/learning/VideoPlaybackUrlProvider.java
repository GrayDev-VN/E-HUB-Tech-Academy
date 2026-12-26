package com.ehub.service.learning;

import com.ehub.dto.course.CourseVideoInfo;

import java.util.Optional;

public interface VideoPlaybackUrlProvider {

    Optional<String> getPlaybackUrl(CourseVideoInfo video);
}
