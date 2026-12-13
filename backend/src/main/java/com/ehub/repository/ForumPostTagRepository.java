package com.ehub.repository;
import com.ehub.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ForumPostTagRepository extends JpaRepository<ForumPostTag, ForumPostTagId> {
    List<ForumPostTag> findByIdPostId(UUID postId);
    void deleteByIdPostId(UUID postId);
    boolean existsByIdTagId(UUID tagId);
}
