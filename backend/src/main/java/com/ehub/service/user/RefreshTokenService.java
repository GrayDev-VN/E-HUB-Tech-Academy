package com.ehub.service.user;

import com.ehub.dto.user.LoginResponse;
import com.ehub.entity.user.RefreshToken;
import com.ehub.entity.user.User;
import com.ehub.entity.user.UserStatus;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.user.UserMapper;
import com.ehub.repository.user.RefreshTokenRepository;
import com.ehub.repository.user.UserRepository;
import com.ehub.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private static final int TOKEN_BYTES = 32;
    private final SecureRandom random = new SecureRandom();

    private final RefreshTokenRepository refreshTokens;
    private final UserRepository users;
    private final UserMapper userMapper;
    private final JwtService jwtService;

    @Value("${app.auth.refresh-token-days:30}")
    private long refreshTokenDays;

    @Transactional
    public String issueFor(java.util.UUID userId, int authenticatedVersion) {
        User user = users.lockProfile(userId)
                .filter(account -> account.getStatus() == UserStatus.ACTIVE)
                .filter(User::isEmailVerified)
                .filter(account -> account.getTokenVersion() == authenticatedVersion)
                .orElseThrow(() -> new BaseException(ErrorCode.AUTH_REQUIRED));
        String rawToken = newRawToken();
        refreshTokens.save(new RefreshToken(user.getId(), hash(rawToken), user.getTokenVersion(),
                Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS)));
        return rawToken;
    }

    @Transactional
    public RotatedSession rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) throw new BaseException(ErrorCode.AUTH_REQUIRED);
        RefreshToken current = refreshTokens.lockByTokenHash(hash(rawToken))
                .orElseThrow(() -> new BaseException(ErrorCode.AUTH_REQUIRED));
        Instant now = Instant.now();
        if (current.getRevokedAt() != null || !current.getExpiresAt().isAfter(now)) {
            throw new BaseException(ErrorCode.AUTH_REQUIRED);
        }
        User user = users.findById(current.getUserId())
                .filter(account -> account.getStatus() == UserStatus.ACTIVE)
                .filter(User::isEmailVerified)
                .filter(account -> account.getTokenVersion() == current.getTokenVersion())
                .orElseThrow(() -> new BaseException(ErrorCode.AUTH_REQUIRED));

        String replacement = newRawToken();
        current.revoke(now);
        refreshTokens.save(new RefreshToken(user.getId(), hash(replacement), user.getTokenVersion(),
                now.plus(refreshTokenDays, ChronoUnit.DAYS)));
        LoginResponse response = jwtService.issue(user, userMapper.toResponse(user));
        return new RotatedSession(response, replacement);
    }

    private String newRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is not available", impossible);
        }
    }

    public record RotatedSession(LoginResponse response, String refreshToken) {}
}
