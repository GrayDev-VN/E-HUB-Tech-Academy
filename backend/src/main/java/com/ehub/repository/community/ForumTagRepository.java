package com.ehub.repository.community;

import com.ehub.entity.community.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ForumTagRepository extends JpaRepository<Tag, UUID> {
    Page<Tag> findByNameContainingIgnoreCase(String name, Pageable pageable);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, UUID id);
}
