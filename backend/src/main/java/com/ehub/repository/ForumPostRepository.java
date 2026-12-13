package com.ehub.repository;

import com.ehub.entity.ForumPost;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface ForumPostRepository extends JpaRepository<ForumPost, UUID> {
    @Query("""
        select p from ForumPost p where p.deletedAt is null
        and (:q = '' or locate(lower(:q), lower(p.title)) > 0 or locate(lower(:q), lower(p.content)) > 0)
        and (:topicId is null or p.topicId = :topicId)
        and (:tagId is null or exists (select t from ForumPostTag t where t.id.postId = p.id and t.id.tagId = :tagId))
        """)
    Page<ForumPost> search(@Param("q") String q, @Param("topicId") UUID topicId,
                          @Param("tagId") UUID tagId, Pageable pageable);

    Optional<ForumPost> findByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ForumPost p where p.id = :id and p.deletedAt is null")
    Optional<ForumPost> lockVisible(@Param("id") UUID id);

    boolean existsByTopicId(UUID topicId);

    @Query(value = """
        select id as "id", display_name as "displayName", avatar_url as "avatarUrl",
               role as "role", status as "status" from users where id = :id
        """, nativeQuery = true)
    Optional<ActorView> findActor(@Param("id") UUID id);

    interface ActorView {
        UUID getId();
        String getDisplayName();
        String getAvatarUrl();
        String getRole();
        String getStatus();
    }
}
