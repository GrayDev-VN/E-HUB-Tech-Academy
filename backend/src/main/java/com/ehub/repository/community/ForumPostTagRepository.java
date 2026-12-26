package com.ehub.repository.community;

import com.ehub.entity.community.ForumPostTag;
import com.ehub.entity.community.ForumPostTagId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ForumPostTagRepository extends JpaRepository<ForumPostTag, ForumPostTagId> {
    boolean existsById_TagId(UUID tagId);

    @Query("select link from ForumPostTag link where link.id.postId = :postId")
    List<ForumPostTag> findAllForPost(@Param("postId") UUID postId);

    @Modifying
    @Query("delete from ForumPostTag link where link.id.postId = :postId")
    void deleteAllForPost(@Param("postId") UUID postId);
}
