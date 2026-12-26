package com.ehub.repository.community;

import com.ehub.entity.community.ForumPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ForumPostRepository extends JpaRepository<ForumPost, UUID> {
    boolean existsByTopicId(UUID topicId);
    Page<ForumPost> findByDeletedAtIsNull(Pageable pageable);

    Page<ForumPost> findByTopicIdAndDeletedAtIsNull(UUID topicId, Pageable pageable);

    @Query(value = """
            select p from ForumPost p
            where p.deletedAt is null
              and (:topicId is null or p.topicId = :topicId)
              and (:tagId is null or exists (
                  select link.id.postId from ForumPostTag link
                  where link.id.postId = p.id and link.id.tagId = :tagId
              ))
              and (:keyword = '' or lower(p.title) like lower(concat('%', :keyword, '%'))
                   or lower(p.content) like lower(concat('%', :keyword, '%')))
            """,
            countQuery = """
            select count(p) from ForumPost p
            where p.deletedAt is null
              and (:topicId is null or p.topicId = :topicId)
              and (:tagId is null or exists (
                  select link.id.postId from ForumPostTag link
                  where link.id.postId = p.id and link.id.tagId = :tagId
              ))
              and (:keyword = '' or lower(p.title) like lower(concat('%', :keyword, '%'))
                   or lower(p.content) like lower(concat('%', :keyword, '%')))
            """)
    Page<ForumPost> searchVisible(@Param("topicId") UUID topicId,
                                  @Param("tagId") UUID tagId,
                                  @Param("keyword") String keyword,
                                  Pageable pageable);

    Optional<ForumPost> findByIdAndDeletedAtIsNull(UUID id);
}
