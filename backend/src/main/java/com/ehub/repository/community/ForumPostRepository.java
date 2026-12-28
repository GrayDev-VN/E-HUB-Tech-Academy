package com.ehub.repository.community;

import com.ehub.entity.community.ForumPost;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ForumPostRepository extends JpaRepository<ForumPost, UUID> {
    boolean existsByTopicId(UUID topicId);
    @Query(value = """
            select p from ForumPost p
            where p.deletedAt is null
              and (:topicId is null or p.topicId = :topicId)
              and (:tagId is null or exists (
                  select link.id.postId from ForumPostTag link
                  where link.id.postId = p.id and link.id.tagId = :tagId
              ))
              and (:pattern = '' or lower(p.title) like lower(:pattern) escape '!'
                   or lower(p.content) like lower(:pattern) escape '!')
            """,
            countQuery = """
            select count(p) from ForumPost p
            where p.deletedAt is null
              and (:topicId is null or p.topicId = :topicId)
              and (:tagId is null or exists (
                  select link.id.postId from ForumPostTag link
                  where link.id.postId = p.id and link.id.tagId = :tagId
              ))
              and (:pattern = '' or lower(p.title) like lower(:pattern) escape '!'
                   or lower(p.content) like lower(:pattern) escape '!')
            """)
    Page<ForumPost> searchVisible(@Param("topicId") UUID topicId,
                                  @Param("tagId") UUID tagId,
                                  @Param("pattern") String pattern,
                                  Pageable pageable);

    Optional<ForumPost> findByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ForumPost p where p.id = :id and p.deletedAt is null")
    Optional<ForumPost> lockVisiblePost(@Param("id") UUID id);
}
