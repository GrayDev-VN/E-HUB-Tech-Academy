package com.ehub.service;

import com.ehub.dto.CourseVideoInfo;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Profile("local")
public class LocalMockVideoPlaybackUrlProvider implements VideoPlaybackUrlProvider {

    @Override
    public Optional<String> getPlaybackUrl(CourseVideoInfo video) {
        // Chưa có nguồn video thật nên giao diện dùng player mô phỏng.
        return Optional.empty();
    }
}
