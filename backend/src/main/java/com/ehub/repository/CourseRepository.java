package com.ehub.repository;

import com.ehub.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.EntityGraph;        // Chi dinh load kem quan he trong cung 1 cau SQL

import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID>, JpaSpecificationExecutor<Course> {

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