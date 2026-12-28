package com.ehub.service.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.ehub.dto.notification.NotificationResponse;
import com.ehub.entity.notification.Notification;
import com.ehub.entity.notification.NotificationType;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.notification.NotificationMapper;
import com.ehub.repository.notification.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Spy
    private NotificationMapper notificationMapper = new NotificationMapper();

    @InjectMocks
    private NotificationService notificationService;

    private final UUID userId = UUID.randomUUID();
    private final UUID orderId = UUID.randomUUID();

    private Notification stored(UUID owner, Instant readAt) {
        return Notification.builder()
                .id(UUID.randomUUID())
                .userId(owner)
                .type(NotificationType.SYSTEM)
                .title("t")
                .content("c")
                .createdAt(Instant.now())
                .readAt(readAt)
                .build();
    }

    @Test
    @DisplayName("create: lưu thông báo mới với createdAt có giá trị, readAt null khi chưa trùng")
    void create_insertsEventAndReturnsStoredRow() {
        Notification stored = Notification.builder().id(UUID.randomUUID()).userId(userId)
                .type(NotificationType.ORDER_PAYMENT).title("Thanh toán").content("Nội dung")
                .referenceType("PAYMENT").referenceId(orderId).createdAt(Instant.now()).build();
        when(notificationRepository.insertEventIfAbsent(userId, "ORDER_PAYMENT", "Thanh toán", "Nội dung", "PAYMENT", orderId))
                .thenReturn(1);
        when(notificationRepository.findFirstByUserIdAndTypeAndReferenceTypeAndReferenceId(
                userId, NotificationType.ORDER_PAYMENT, "PAYMENT", orderId)).thenReturn(Optional.of(stored));

        NotificationResponse res = notificationService.create(
                userId, NotificationType.ORDER_PAYMENT, "Thanh toán", "Nội dung", "PAYMENT", orderId);

        verify(notificationRepository).insertEventIfAbsent(userId, "ORDER_PAYMENT", "Thanh toán", "Nội dung", "PAYMENT", orderId);
        verify(notificationRepository, never()).save(any(Notification.class));
        assertNotNull(res);
        assertEquals(stored.getId(), res.getId());
    }

    @Test
    @DisplayName("create: cùng sự kiện đã có thì trả bản cũ, không save")
    void create_duplicateReturnsExisting() {
        Notification existing = stored(userId, null);
        when(notificationRepository.insertEventIfAbsent(userId, "ORDER_PAYMENT", "Thanh toán", "Nội dung", "PAYMENT", orderId))
                .thenReturn(0);
        when(notificationRepository.findFirstByUserIdAndTypeAndReferenceTypeAndReferenceId(
                userId, NotificationType.ORDER_PAYMENT, "PAYMENT", orderId)).thenReturn(Optional.of(existing));

        NotificationResponse res = notificationService.create(
                userId, NotificationType.ORDER_PAYMENT, "Thanh toán", "Nội dung", "PAYMENT", orderId);

        assertEquals(existing.getId(), res.getId());
        verify(notificationRepository, times(1)).insertEventIfAbsent(
                userId, "ORDER_PAYMENT", "Thanh toán", "Nội dung", "PAYMENT", orderId);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    @DisplayName("create: reference null thì bỏ qua kiểm tra trùng và lưu")
    void create_nullReferenceSkipsLookup() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setId(UUID.randomUUID());
            return n;
        });

        notificationService.create(userId, NotificationType.SYSTEM, "Hệ thống", "Nội dung", null, null);

        verify(notificationRepository, never()).findFirstByUserIdAndTypeAndReferenceTypeAndReferenceId(
                any(), any(), any(), any());
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("getMyNotifications: unreadOnly chọn đúng query")
    void getMyNotifications_picksQuery() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Notification> page = new PageImpl<>(List.of(stored(userId, null)));
        when(notificationRepository.findByUserIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(userId, pageable))
                .thenReturn(page);
        when(notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable)).thenReturn(page);

        notificationService.getMyNotifications(userId, true, pageable);
        verify(notificationRepository).findByUserIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(userId, pageable);
        verify(notificationRepository, never()).findByUserIdOrderByCreatedAtDescIdDesc(any(), any());

        Page<NotificationResponse> all = notificationService.getMyNotifications(userId, false, pageable);
        verify(notificationRepository).findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        assertEquals(1, all.getTotalElements());
    }

    @Test
    @DisplayName("markAsRead: người nhận đánh dấu đã đọc thì readAt được set")
    void markAsRead_setsReadAt() {
        Notification n = stored(userId, null);
        when(notificationRepository.findByIdAndUserId(n.getId(), userId)).thenReturn(Optional.of(n));

        NotificationResponse res = notificationService.markAsRead(userId, n.getId());

        assertNotNull(n.getReadAt());
        assertEquals(0, n.getReadAt().getNano() % 1000, "readAt phải cắt tới micro giây như TIMESTAMPTZ");
        assertEquals(n.getReadAt(), res.getReadAt());
    }

    @Test
    @DisplayName("markAsRead: đã đọc rồi thì giữ nguyên readAt cũ")
    void markAsRead_keepsOriginalReadAt() {
        Instant old = Instant.parse("2026-01-01T00:00:00Z");
        Notification n = stored(userId, old);
        when(notificationRepository.findByIdAndUserId(n.getId(), userId)).thenReturn(Optional.of(n));

        NotificationResponse res = notificationService.markAsRead(userId, n.getId());

        assertSame(old, n.getReadAt());
        verify(notificationRepository, never()).save(any());
        assertEquals(old, res.getReadAt());
    }

    @Test
    @DisplayName("markAsRead: người khác đánh dấu thì ném NOTIFICATION_ACCESS_DENIED, readAt vẫn null")
    void markAsRead_otherUserDenied() {
        Notification n = stored(userId, null);
        UUID otherUser = UUID.randomUUID();
        when(notificationRepository.findByIdAndUserId(n.getId(), otherUser)).thenReturn(Optional.empty());
        when(notificationRepository.existsById(n.getId())).thenReturn(true);

        BaseException ex = assertThrows(BaseException.class,
                () -> notificationService.markAsRead(otherUser, n.getId()));

        assertEquals(ErrorCode.NOTIFICATION_ACCESS_DENIED, ex.getErrorCode());
        assertNull(n.getReadAt());
    }

    @Test
    @DisplayName("markAsRead: không tìm thấy thì ném NOTIFICATION_NOT_FOUND")
    void markAsRead_notFound() {
        UUID id = UUID.randomUUID();
        when(notificationRepository.findByIdAndUserId(id, userId)).thenReturn(Optional.empty());

        BaseException ex = assertThrows(BaseException.class, () -> notificationService.markAsRead(userId, id));

        assertEquals(ErrorCode.NOTIFICATION_NOT_FOUND, ex.getErrorCode());
    }
}
