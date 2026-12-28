package com.ehub.service.user;

import com.ehub.dto.user.UserResponse;
import com.ehub.entity.user.User;
import com.ehub.entity.user.UserRole;
import com.ehub.entity.user.UserStatus;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceAdminStatusTest {
    @Mock private UserRepository users;
    @Mock private UserMapper mapper;
    @Mock private PasswordEncoder passwords;
    @Mock private JwtService tokens;
    @Mock private ApplicationEventPublisher events;
    @Mock private AccountEmailService emailService;

    private UserService service;

    @BeforeEach
    void setUp() {
        when(passwords.encode(anyString())).thenReturn("dummy-hash");
        service = new UserService(users, mapper, passwords, tokens, events, emailService);
    }

    @Test
    void blockingTheLastActiveAdminReturnsConflictWithoutChangingAccount() {
        UUID adminId = UUID.randomUUID();
        User admin = admin(adminId, "admin@example.invalid");
        when(users.findRoleById(adminId)).thenReturn(Optional.of(UserRole.ADMIN));
        when(users.lockProfile(adminId)).thenReturn(Optional.of(admin));
        when(users.lockActiveAdmins()).thenReturn(List.of(admin));

        BaseException error = assertThrows(BaseException.class,
                () -> service.updateAdminUserStatus(adminId, UserStatus.BLOCKED));

        assertEquals(ErrorCode.LAST_ACTIVE_ADMIN, error.getErrorCode());
        assertEquals(UserStatus.ACTIVE, admin.getStatus());
        assertEquals(0, admin.getTokenVersion());
        verify(users, never()).flush();
    }

    @Test
    void blockingAnAdminIsAllowedWhenAnotherActiveAdminRemains() {
        UUID adminId = UUID.randomUUID();
        User admin = admin(adminId, "admin@example.invalid");
        User otherAdmin = admin(UUID.randomUUID(), "other@example.invalid");
        UserResponse expected = new UserResponse(adminId, admin.getEmail(), admin.getDisplayName(),
                UserRole.ADMIN, UserStatus.BLOCKED, null, null);
        when(users.findRoleById(adminId)).thenReturn(Optional.of(UserRole.ADMIN));
        when(users.lockProfile(adminId)).thenReturn(Optional.of(admin));
        when(users.lockActiveAdmins()).thenReturn(List.of(admin, otherAdmin));
        when(mapper.toResponse(admin)).thenReturn(expected);

        UserResponse response = service.updateAdminUserStatus(adminId, UserStatus.BLOCKED);

        assertEquals(expected, response);
        assertEquals(UserStatus.BLOCKED, admin.getStatus());
        assertEquals(1, admin.getTokenVersion());
        var order = inOrder(users);
        order.verify(users).lockActiveAdmins();
        order.verify(users).lockProfile(adminId);
        order.verify(users).flush();
    }

    private static User admin(UUID id, String email) {
        User user = User.learner(email, "password-hash", "Admin");
        ReflectionTestUtils.setField(user, "id", id);
        ReflectionTestUtils.setField(user, "role", UserRole.ADMIN);
        return user;
    }
}
