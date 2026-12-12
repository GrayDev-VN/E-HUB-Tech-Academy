package com.ehub.repository;

import com.ehub.entity.Notification;
import com.ehub.entity.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByUserIdOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);

    Page<Notification> findByUserIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);

    Optional<Notification> findFirstByUserIdAndTypeAndReferenceTypeAndReferenceId(UUID userId, NotificationType type, String referenceType, UUID referenceId);
}
