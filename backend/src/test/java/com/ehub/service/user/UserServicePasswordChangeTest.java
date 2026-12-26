package com.ehub.service.user;

import com.ehub.entity.user.User;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.user.UserMapper;
import com.ehub.repository.user.UserRepository;
import com.ehub.security.jwt.JwtService;
import com.ehub.service.email.AccountEmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServicePasswordChangeTest {
    @Mock private UserRepository users;
    @Mock private UserMapper mapper;
    @Mock private PasswordEncoder passwords;
    @Mock private JwtService tokens;
    @Mock private ApplicationEventPublisher events;
    @Mock private AccountEmailService emailService;

    private UserService service;

    @BeforeEach
    void setUp() {
        when(passwords.encode(anyString())).thenReturn("encoded-password");
        service = new UserService(users, mapper, passwords, tokens, events, emailService);
    }

    @Test
    void changesPasswordAndIncrementsTokenVersionAfterCurrentPasswordMatches() {
        UUID userId = UUID.randomUUID();
        User user = learner(userId);
        when(users.lockProfile(userId)).thenReturn(Optional.of(user));
        when(passwords.matches("old-password", "old-hash")).thenReturn(true);

        service.changePassword(userId, "old-password", "new-password-123");

        assertEquals(1, user.getTokenVersion());
        verify(users).flush();
        verify(passwords).encode("new-password-123");
    }

    @Test
    void rejectsIncorrectCurrentPasswordWithoutChangingAccount() {
        UUID userId = UUID.randomUUID();
        User user = learner(userId);
        when(users.lockProfile(userId)).thenReturn(Optional.of(user));
        when(passwords.matches("wrong-password", "old-hash")).thenReturn(false);

        BaseException error = assertThrows(BaseException.class,
                () -> service.changePassword(userId, "wrong-password", "new-password-123"));

        assertEquals(ErrorCode.CURRENT_PASSWORD_INCORRECT, error.getErrorCode());
        assertEquals(0, user.getTokenVersion());
        verify(users, never()).flush();
        verify(passwords, never()).encode("new-password-123");
    }

    @Test
    void rejectsPasswordChangeForUnverifiedAccount() {
        UUID userId = UUID.randomUUID();
        User user = User.learner("learner@example.invalid", "old-hash", "Learner");
        ReflectionTestUtils.setField(user, "id", userId);
        when(users.lockProfile(userId)).thenReturn(Optional.of(user));

        BaseException error = assertThrows(BaseException.class,
                () -> service.changePassword(userId, "old-password", "new-password-123"));

        assertEquals(ErrorCode.AUTH_REQUIRED, error.getErrorCode());
        assertEquals(0, user.getTokenVersion());
        verify(passwords, never()).matches("old-password", "old-hash");
        verify(users, never()).flush();
    }

    @Test
    void rejectsNewPasswordExceedingBcryptByteLimit() {
        UUID userId = UUID.randomUUID();
        User user = learner(userId);
        when(users.lockProfile(userId)).thenReturn(Optional.of(user));
        when(passwords.matches("old-password", "old-hash")).thenReturn(true);
        String tooLongInUtf8 = "é".repeat(37);

        BaseException error = assertThrows(BaseException.class,
                () -> service.changePassword(userId, "old-password", tooLongInUtf8));

        assertEquals(ErrorCode.VALIDATION_FAILED, error.getErrorCode());
        assertEquals(0, user.getTokenVersion());
        verify(users, never()).flush();
    }

    private static User learner(UUID id) {
        User user = User.learner("learner@example.invalid", "old-hash", "Learner");
        user.verifyEmail();
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
