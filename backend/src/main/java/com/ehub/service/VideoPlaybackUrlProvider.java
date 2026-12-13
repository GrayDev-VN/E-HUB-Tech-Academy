package com.ehub.service;

import com.ehub.dto.CourseVideoInfo;

import java.util.Optional;

public interface VideoPlaybackUrlProvider {

    Optional<String> getPlaybackUrl(CourseVideoInfo video);
}
