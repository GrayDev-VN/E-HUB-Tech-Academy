package com.ehub.entity.course;

import com.ehub.entity.category.Category;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "courses",
        check = @CheckConstraint(
                name = "ck_courses_price_type",
                constraint = "(type = 'FREE' AND price = 0) OR (type = 'PAID' AND price > 0)"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder

public class Course implements Persistable<UUID> {

    @Id
    @Builder.Default
    @Setter(AccessLevel.NONE)       // Khong cho doi Id
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false) // LAZY chi load Category khi that su can
    @JoinColumn(name = "category_id", nullable = false)  // Cot khoa ngoai trong bang courses
    private Category category;

    @Column(name = "title", nullable = false,length = 255)
    private String title;

    @Column(name = "slug", nullable = false, unique = true, length = 255)
    private String slug;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")        // Khong gioi han do dai
    private String description;

    @Column(name = "syllabus_text", nullable = false, columnDefinition = "TEXT")
    private String syllabusText;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 16)
    private CourseType type;

    @Column(name = "price", nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Column(name = "thumbnail_object_key", columnDefinition = "TEXT")
    private String thumbnailObjectKey;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant updatedAt;

    @Override
    public boolean isNew() {
        return createdAt == null;
    }
}
