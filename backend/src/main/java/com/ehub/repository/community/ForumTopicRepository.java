package com.ehub.repository.community;

import com.ehub.entity.community.Topic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ForumTopicRepository extends JpaRepository<Topic, UUID> {
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, UUID id);
}
