package com.ehub.entity.course;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

// File PDF đính kèm của khóa học . Một course có 0..N attachment.
@Entity
@Table(name = "course_attachments",
        uniqueConstraints = @UniqueConstraint(name = "uq_course_attachments_object_key", columnNames = "object_key"),
        indexes = @Index(name = "idx_course_attachments_course_id", columnList = "course_id"),
        check = @CheckConstraint(name = "ck_course_attachments_size_positive", constraint = "size_bytes > 0"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class CourseAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Setter(AccessLevel.NONE)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "object_key", nullable = false, columnDefinition = "TEXT")
    private String objectKey;                              // Key trên MinIO, KHÔNG trả ra API

    @Column(name = "original_name", nullable = false, columnDefinition = "TEXT")
    private String originalName;

    @Column(name = "content_type", nullable = false, length = 255)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;
}