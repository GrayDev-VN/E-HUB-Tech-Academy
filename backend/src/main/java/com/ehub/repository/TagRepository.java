package com.ehub.repository;
import com.ehub.entity.Tag;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface TagRepository extends JpaRepository<Tag, UUID> {
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Tag t where t.id = :id")
    Optional<Tag> lockById(@Param("id") UUID id);
    @Query("select t from Tag t where :q = '' or locate(lower(:q), lower(t.name)) > 0")
    Page<Tag> search(@Param("q") String q, Pageable pageable);
}
