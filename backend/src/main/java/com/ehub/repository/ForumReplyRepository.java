package com.ehub.repository;

import com.ehub.entity.ForumReply;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface ForumReplyRepository extends JpaRepository<ForumReply, UUID> {
    @Query("""
        select r from ForumReply r where r.postId = :postId and r.deletedAt is null
        and (r.parentId is null or exists (select parent from ForumReply parent
             where parent.id = r.parentId and parent.postId = r.postId
             and parent.parentId is null and parent.deletedAt is null))
        """)
    Page<ForumReply> findVisible(@Param("postId") UUID postId, Pageable pageable);
    Optional<ForumReply> findByIdAndPostIdAndDeletedAtIsNull(UUID id, UUID postId);
}
