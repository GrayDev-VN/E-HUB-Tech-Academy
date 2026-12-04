package com.ehub.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ehub.dto.NotificationResponse;
import com.ehub.entity.Notification;
import com.ehub.entity.NotificationType;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.NotificationMapper;
import com.ehub.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;

    /**
     * Helper nội bộ cho User/Order/Refund service gọi; không có API public nhận recipient tùy ý.
     * <p>
     * referenceType + referenceId định danh SỰ KIỆN (vd "PAYMENT" + paymentId, "REFUND" + refundId),
     * không phải đơn hàng: cùng (userId, type, referenceType, referenceId) chỉ tạo 1 thông báo (FR-033).
     * Truyền cả hai null khi không cần chống trùng (vd thông báo SYSTEM).
     * <p>
     * Chạy chung transaction của caller: gọi ở cuối nghiệp vụ, vì lỗi tại đây làm rollback cả transaction đó.
     */
    @Transactional
    public NotificationResponse create(UUID userId, NotificationType type, String title, String content,
            String referenceType, UUID referenceId) {
        if (referenceType != null && referenceId != null) {
            // shortcut: check-then-insert, chưa chặn tuyệt đối khi 2 request đồng thời;
            // cần unique index (user_id, type, reference_type, reference_id) ở migration mới do Leader cấp version.
            Optional<Notification> existing = notificationRepository
                    .findFirstByUserIdAndTypeAndReferenceTypeAndReferenceId(userId, type, referenceType, referenceId);
            if (existing.isPresent()) {
                return notificationMapper.toResponse(existing.get());
            }
        }

        Notification saved = notificationRepository.save(Notification.builder()
                .userId(userId)
                .type(type)
                .title(title)
                .content(content)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .createdAt(now())
                .build());
        log.info("[Notification] Tạo thông báo {} cho user {}", saved.getId(), userId);
        return notificationMapper.toResponse(saved);
    }

    public Page<NotificationResponse> getMyNotifications(UUID userId, boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByUserIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(userId, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        return page.map(notificationMapper::toResponse);
    }

    @Transactional
    public NotificationResponse markAsRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOTIFICATION_NOT_FOUND));
        if (!notification.getUserId().equals(userId)) {
            throw new BaseException(ErrorCode.NOTIFICATION_ACCESS_DENIED);
        }
        // Idempotent: đã đọc thì giữ nguyên readAt cũ.
        if (notification.getReadAt() == null) {
            notification.setReadAt(now());
            // save tường minh để không phụ thuộc dirty checking (class đang readOnly = true).
            notification = notificationRepository.save(notification);
        }
        return notificationMapper.toResponse(notification);
    }

    // TIMESTAMPTZ của Postgres chỉ lưu tới micro giây; cắt trước để response khớp giá trị trong DB.
    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
