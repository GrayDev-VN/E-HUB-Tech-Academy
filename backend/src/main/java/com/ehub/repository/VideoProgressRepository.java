package com.ehub.repository;

import com.ehub.entity.VideoProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VideoProgressRepository extends JpaRepository<VideoProgress, UUID> {

    Optional<VideoProgress> findByUserIdAndCourseVideoId(UUID userId, UUID courseVideoId);

    List<VideoProgress> findByUserIdAndCourseVideoIdIn(
            UUID userId,
            Collection<UUID> courseVideoIds
    );
}
