package com.ehub.entity.support;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "support_requests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SupportRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, length = 320)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SupportTopic topic;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_status", nullable = false, length = 16)
    private SupportEmailStatus emailStatus = SupportEmailStatus.PENDING;

    @Column(name = "email_attempts", nullable = false)
    private int emailAttempts;

    @Column(name = "email_last_attempt_at")
    private Instant emailLastAttemptAt;

    @Column(name = "email_next_attempt_at")
    private Instant emailNextAttemptAt;

    public SupportRequest(String name, String email, SupportTopic topic, String message) {
        this.name = name;
        this.email = email;
        this.topic = topic;
        this.message = message;
        this.emailNextAttemptAt = Instant.now();
    }

    public void markRead(Instant now) {
        if (readAt == null) readAt = now;
    }

    public boolean canResend(int expectedAttempts) {
        return emailAttempts == expectedAttempts
                && (emailStatus == SupportEmailStatus.FAILED || emailStatus == SupportEmailStatus.UNKNOWN);
    }

    public boolean isEmailDue(Instant now) {
        return emailNextAttemptAt != null && !emailNextAttemptAt.isAfter(now)
                && (emailStatus == SupportEmailStatus.PENDING || emailStatus == SupportEmailStatus.RETRYING);
    }

    public void startEmail(Instant now) {
        emailStatus = SupportEmailStatus.SENDING;
        emailAttempts++;
        emailLastAttemptAt = now;
        emailNextAttemptAt = null;
    }

    public void emailAccepted() {
        emailStatus = SupportEmailStatus.ACCEPTED;
    }

    public void emailFailed(Instant now, boolean retryable) {
        if (retryable && emailAttempts < 3) {
            emailStatus = SupportEmailStatus.RETRYING;
            emailNextAttemptAt = now.plus(Duration.ofMinutes(emailAttempts == 1 ? 1 : 5));
        } else {
            emailStatus = SupportEmailStatus.FAILED;
        }
    }
}
