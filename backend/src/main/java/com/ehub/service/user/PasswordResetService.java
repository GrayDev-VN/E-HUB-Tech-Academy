package com.ehub.service.user;

import com.ehub.entity.user.PasswordResetToken;
import com.ehub.entity.user.User;
import com.ehub.entity.user.UserStatus;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.user.PasswordResetTokenRepository;
import com.ehub.repository.user.UserRepository;
import com.ehub.service.settings.AppSettingsService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PasswordResetService {
    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final AppSettingsService settings;
    private final PasswordEncoder passwords;
    private final ApplicationEventPublisher events;
    private final SecureRandom random = new SecureRandom();

    public record EmailRequested(String email, String token, int expiresInMinutes) {
        @Override
        public String toString() { return "PasswordResetEmailRequested"; }
    }

    @Async("passwordResetExecutor")
    @Transactional
    public void request(String email) {
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        User user = users.findIdByNormalizedEmail(normalized).flatMap(users::lockProfile)
                .filter(this::eligible)
                .filter(account -> account.getEmail().equalsIgnoreCase(normalized))
                .orElse(null);
        if (user == null) return;

        Instant now = Instant.now();
        if (tokens.existsByUserIdAndTokenVersionAndCreatedAtAfter(
                user.getId(), user.getTokenVersion(), now.minusSeconds(60))) return;

        int expiresInMinutes = settings.get().passwordResetMinutes();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new PasswordResetToken(user.getId(), hash(token), user.getTokenVersion(),
                now, now.plus(expiresInMinutes, ChronoUnit.MINUTES)));
        events.publishEvent(new EmailRequested(user.getEmail(), token, expiresInMinutes));
    }

    @Transactional
    public void reset(String rawToken, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BaseException(ErrorCode.VALIDATION_FAILED);
        }
        String hash = hash(rawToken);
        User user = tokens.findUserIdByHash(hash).flatMap(users::lockProfile)
                .filter(this::eligible)
                .orElseThrow(() -> new BaseException(ErrorCode.INVALID_PASSWORD_RESET));
        Instant now = Instant.now();
        PasswordResetToken token = tokens.findByTokenHash(hash)
                .filter(candidate -> candidate.getUsedAt() == null && candidate.getExpiresAt().isAfter(now))
                .filter(candidate -> candidate.getTokenVersion() == user.getTokenVersion())
                .orElseThrow(() -> new BaseException(ErrorCode.INVALID_PASSWORD_RESET));
        token.consume(now);
        user.updateCredentials(user.getEmail(), passwords.encode(password));
    }

    private boolean eligible(User user) {
        return user.getStatus() == UserStatus.ACTIVE && user.isEmailVerified();
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
