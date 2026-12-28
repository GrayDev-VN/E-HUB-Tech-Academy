package com.ehub.repository.course;

import com.ehub.entity.course.Course;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;        // Chi dinh load kem quan he trong cung 1 cau SQL

import java.util.Optional;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID>, JpaSpecificationExecutor<Course> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Course c where c.id = :id")
    Optional<Course> lockById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select c from Course c where c.id = :id")
    Optional<Course> lockForEnrollment(@Param("id") UUID id);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    boolean existsByCategoryId(UUID categoryId);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Course> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Course> findByTitleContainingIgnoreCase(String keywork, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "category")                       // Catalog public: lấy luôn category, tránh N+1
    Page<Course> findAll(Specification<Course> spec, Pageable pageable);
}
