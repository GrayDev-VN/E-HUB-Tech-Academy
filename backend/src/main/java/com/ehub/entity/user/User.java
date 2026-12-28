package com.ehub.entity.user;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uq_users_email", columnNames = "email"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 320)
    private String email;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "avatar_url", columnDefinition = "TEXT")
    private String avatarUrl;

    public void changeAvatar(String url) { avatarUrl = url; }

    public void changeFullName(String name) {
        fullName = name.isBlank() ? null : name.strip();
    }

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private UserStatus status;

    @Column(name = "token_version", nullable = false)
    private int tokenVersion;

    @Column(nullable = false)
    private boolean emailVerified;

    @Column(length = 64)
    private String emailVerificationHash;

    private Instant emailVerificationExpiresAt;

    @Column(length = 320)
    private String pendingEmail;

    @Column(length = 64)
    private String pendingEmailVerificationHash;

    private Instant pendingEmailVerificationExpiresAt;

    public void requestEmailChange(String address, String tokenHash, Instant expiresAt) {
        pendingEmail = address;
        pendingEmailVerificationHash = tokenHash;
        pendingEmailVerificationExpiresAt = expiresAt;
    }

    public void requireEmailVerification(String tokenHash, Instant expiresAt) {
        emailVerified = false;
        emailVerificationHash = tokenHash;
        emailVerificationExpiresAt = expiresAt;
    }

    public void verifyEmail() {
        emailVerified = true;
        emailVerificationHash = null;
        emailVerificationExpiresAt = null;
    }

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public void updateCredentials(String address, String encodedPassword) {
        email = address;
        passwordHash = encodedPassword;
        tokenVersion++;
        clearPendingEmail();
    }

    private void clearPendingEmail() {
        pendingEmail = null;
        pendingEmailVerificationHash = null;
        pendingEmailVerificationExpiresAt = null;
    }

    public void rename(String name) {
        this.displayName = name.strip();
    }

    public void changeStatus(UserStatus nextStatus) {
        if (status != nextStatus) {
            status = nextStatus;
            tokenVersion++;
            clearPendingEmail();
        }
    }

    public static User learner(String email, String passwordHash, String displayName) {
        User user = new User();
        user.email = email;
        user.passwordHash = passwordHash;
        user.displayName = displayName;
        user.role = UserRole.LEARNER;
        user.status = UserStatus.ACTIVE;
        return user;
    }
}
