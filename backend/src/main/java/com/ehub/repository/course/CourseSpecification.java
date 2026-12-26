package com.ehub.repository.course;

import com.ehub.entity.course.Course;
import com.ehub.entity.course.CourseType;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

public final class CourseSpecification { // Các điều kiện lọc Course dùng cho JpaSpecificationExecutor (EH-017).

    private CourseSpecification() {
    }

    public static Specification<Course> titleContains(String keyword) {
        String pattern = "%" + keyword.toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("title")), pattern);
    }

    public static Specification<Course> inCategory(UUID categoryId) {
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Course> priceType(CourseType type) {   // Lọc theo giá, không theo cột type
        return (root, query, cb) -> type == CourseType.FREE
                ? cb.equal(root.get("price"), BigDecimal.ZERO)
                : cb.greaterThan(root.get("price"), BigDecimal.ZERO);
    }

    public static Specification<Course> priceFrom(BigDecimal minPrice) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<Course> priceTo(BigDecimal maxPrice) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }
}