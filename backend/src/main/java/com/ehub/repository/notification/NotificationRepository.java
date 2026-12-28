package com.ehub.repository.notification;

import com.ehub.entity.notification.Notification;
import com.ehub.entity.notification.NotificationType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByUserIdOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);

    Page<Notification> findByUserIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);

    Optional<Notification> findFirstByUserIdAndTypeAndReferenceTypeAndReferenceId(UUID userId, NotificationType type, String referenceType, UUID referenceId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    @Modifying
    @Query(value = """
            INSERT INTO notifications (user_id, type, title, content, reference_type, reference_id, created_at)
            VALUES (:userId, :type, :title, :content, :referenceType, :referenceId, CURRENT_TIMESTAMP)
            ON CONFLICT (user_id, type, reference_type, reference_id)
            WHERE reference_type IS NOT NULL AND reference_id IS NOT NULL
            DO NOTHING
            """, nativeQuery = true)
    int insertEventIfAbsent(@Param("userId") UUID userId,
                            @Param("type") String type,
                            @Param("title") String title,
                            @Param("content") String content,
                            @Param("referenceType") String referenceType,
                            @Param("referenceId") UUID referenceId);
}
