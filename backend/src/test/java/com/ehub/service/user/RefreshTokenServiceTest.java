package com.ehub.service.user;

import com.ehub.dto.user.LoginResponse;
import com.ehub.dto.user.UserResponse;
import com.ehub.entity.user.RefreshToken;
import com.ehub.entity.user.User;
import com.ehub.entity.user.UserRole;
import com.ehub.entity.user.UserStatus;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.user.UserMapper;
import com.ehub.repository.user.RefreshTokenRepository;
import com.ehub.repository.user.UserRepository;
import com.ehub.security.jwt.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {
    @Mock private RefreshTokenRepository refreshTokens;
    @Mock private UserRepository users;
    @Mock private UserMapper userMapper;
    @Mock private JwtService jwtService;
    @InjectMocks private RefreshTokenService service;

    @BeforeEach
    void configureLifetime() {
        ReflectionTestUtils.setField(service, "refreshTokenDays", 30L);
    }

    @Test
    void rotateRevokesOldTokenAndIssuesAccessAndRefreshPair() throws Exception {
        UUID userId = UUID.randomUUID();
        String raw = "previous-refresh-token";
        RefreshToken old = new RefreshToken(userId, hash(raw), 0, Instant.now().plusSeconds(60));
        User user = User.learner("learner@example.invalid", "hash", "Learner");
        user.verifyEmail();
        UserResponse profile = new UserResponse(userId, "learner@example.invalid", "Learner",
                UserRole.LEARNER, UserStatus.ACTIVE, null, null);
        LoginResponse access = new LoginResponse("access-token", "Bearer", 900, profile);

        when(refreshTokens.lockByTokenHash(hash(raw))).thenReturn(Optional.of(old));
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(profile);
        when(jwtService.issue(user, profile)).thenReturn(access);
        when(refreshTokens.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenService.RotatedSession result = service.rotate(raw);

        assertEquals(access, result.response());
        assertNotNull(result.refreshToken());
        assertEquals(43, result.refreshToken().length());
        assertNotNull(old.getRevokedAt());
        verify(refreshTokens).save(any(RefreshToken.class));
    }

    @Test
    void rotateRejectsUnknownRefreshToken() {
        when(refreshTokens.lockByTokenHash(any())).thenReturn(Optional.empty());

        BaseException error = assertThrows(BaseException.class, () -> service.rotate("not-valid"));

        assertEquals(ErrorCode.AUTH_REQUIRED, error.getErrorCode());
    }

    @Test
    void cannotIssueRefreshTokenWhenCredentialsChangedAfterAuthentication() {
        UUID userId = UUID.randomUUID();
        User user = User.learner("old@example.invalid", "hash", "Learner");
        user.verifyEmail();
        user.updateCredentials("new@example.invalid", "hash");
        when(users.lockProfile(userId)).thenReturn(Optional.of(user));

        BaseException error = assertThrows(BaseException.class, () -> service.issueFor(userId, 0));

        assertEquals(ErrorCode.AUTH_REQUIRED, error.getErrorCode());
        verifyNoInteractions(refreshTokens);
    }

    private static String hash(String token) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.US_ASCII)));
    }
}
