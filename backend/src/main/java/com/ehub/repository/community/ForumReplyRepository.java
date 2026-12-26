package com.ehub.repository.community;

import com.ehub.entity.community.ForumReply;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ForumReplyRepository extends JpaRepository<ForumReply, UUID> {
    long countByPostIdAndDeletedAtIsNull(UUID postId);

    Page<ForumReply> findByPostIdAndParentIdIsNullAndDeletedAtIsNull(UUID postId, Pageable pageable);

    Page<ForumReply> findByPostIdAndParentIdAndDeletedAtIsNull(UUID postId, UUID parentId, Pageable pageable);

    Optional<ForumReply> findByIdAndPostIdAndDeletedAtIsNull(UUID id, UUID postId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ForumReply r where r.id = :id and r.postId = :postId and r.parentId is null and r.deletedAt is null")
    Optional<ForumReply> lockVisibleRoot(@Param("id") UUID id, @Param("postId") UUID postId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ForumReply r where r.id = :id and r.postId = :postId and r.deletedAt is null")
    Optional<ForumReply> lockNotDeleted(@Param("id") UUID id, @Param("postId") UUID postId);
}
