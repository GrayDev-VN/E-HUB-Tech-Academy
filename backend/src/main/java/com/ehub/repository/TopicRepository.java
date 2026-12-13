package com.ehub.repository;
import com.ehub.entity.Topic;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface TopicRepository extends JpaRepository<Topic, UUID> {
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Topic t where t.id = :id")
    Optional<Topic> lockById(@Param("id") UUID id);
    @Query("select t from Topic t where :q = '' or locate(lower(:q), lower(t.name)) > 0")
    Page<Topic> search(@Param("q") String q, Pageable pageable);
}
