package com.ehub.repository.category;

import com.ehub.entity.category.Category;
import org.springframework.data.jpa.repository.JpaRepository;   // Interface co san findAll, findById, save, delete
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);         // dung khi SUA: trung slug voi category KHAC moi la loi


    @Query(value = "select exists(select 1 from courses where category_id = :categoryId)",
                    nativeQuery = true)                         // SQL thuan tren bang course, chua can Entity Course

    boolean hasCourse(@Param("categoryId") UUID categoryId);    // true neu con it nhat 1 khoa hoc thuoc danh muc
}
