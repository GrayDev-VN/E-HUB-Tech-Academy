package com.ehub.repository.learning;

import com.ehub.entity.learning.Note;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NoteRepository extends JpaRepository<Note, UUID> {
    List<Note> findByUserIdAndCourseVideoIdOrderByTimestampSecondsAscCreatedAtAsc(UUID userId, UUID courseVideoId);

    Optional<Note> findByIdAndUserIdAndCourseVideoId(UUID id, UUID userId, UUID courseVideoId);

    Page<Note> findByUserIdAndCourseVideoIdIn(UUID userId, Collection<UUID> courseVideoIds, Pageable pageable);

    Optional<Note> findByIdAndUserId(UUID id, UUID userId);
}
