package com.ehub.service.user;

import com.ehub.dto.user.LoginRequest;
import com.ehub.dto.user.LoginResponse;
import com.ehub.dto.user.UserRequest;
import com.ehub.dto.user.UserResponse;
import com.ehub.common.PageData;
import com.ehub.entity.user.User;
import com.ehub.entity.user.UserRole;
import com.ehub.entity.user.UserStatus;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.user.UserMapper;
import com.ehub.repository.user.UserRepository;
import com.ehub.repository.user.UserSpecification;
import com.ehub.security.jwt.JwtService;
import com.ehub.service.email.AccountEmailService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository users;
    private final UserMapper mapper;
    private final PasswordEncoder passwords;
    private final JwtService tokens;
    private final ApplicationEventPublisher events;
    private final AccountEmailService emailService;
    private final SecureRandom random = new SecureRandom();
    private static final Duration VERIFICATION_LIFETIME = Duration.ofHours(24);
    private final String dummyPasswordHash;
    private static final int ADMIN_MAX_PAGE_SIZE = 100;
    private static final Set<String> ADMIN_SORT_FIELDS = Set.of("createdAt", "displayName", "email", "status");

    public UserService(UserRepository users, UserMapper mapper, PasswordEncoder passwords,
                       JwtService tokens, ApplicationEventPublisher events, AccountEmailService emailService) {
        this.users = users;
        this.mapper = mapper;
        this.passwords = passwords;
        this.tokens = tokens;
        this.events = events;
        this.emailService = emailService;
        this.dummyPasswordHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public UserResponse register(UserRequest request) {
        if (!fitsBcrypt(request.password()) || request.displayName().strip().isEmpty()) {
            throw new BaseException(ErrorCode.VALIDATION_FAILED);
        }
        String email = normalize(request.email());
        User user = users.findIdByNormalizedEmail(email).flatMap(users::lockProfile)
                .filter(account -> normalize(account.getEmail()).equals(email))
                .orElseGet(() -> User.learner(email, passwords.encode(request.password()), request.displayName().strip()));
        Instant now = Instant.now();
        if (user.getId() != null) {
            if (user.isEmailVerified() || user.getStatus() != UserStatus.ACTIVE
                    || !passwords.matches(request.password(), user.getPasswordHash())) {
                throw new BaseException(ErrorCode.EMAIL_ALREADY_EXISTS);
            }
            if (user.getEmailVerificationExpiresAt() != null
                    && user.getEmailVerificationExpiresAt().isAfter(now.plus(VERIFICATION_LIFETIME).minusSeconds(60))) {
                throw new BaseException(ErrorCode.EMAIL_VERIFICATION_RECENTLY_SENT);
            }
        }
        String token = newVerificationToken();
        user.requireEmailVerification(verificationHash(token), now.plus(VERIFICATION_LIFETIME));
        try {
            user = users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            // Hai request đăng ký cùng email có thể cùng đi qua bước kiểm tra phía trên.
            throw new BaseException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
        emailService.sendVerification(user.getEmail(), token);
        return mapper.toResponse(user);
    }

    @Transactional
    public void verifyEmail(String token) {
        String hash = verificationHash(token);
        User signup = users.lockByEmailVerificationHash(hash).orElse(null);
        if (signup != null) {
            if (signup.getStatus() != UserStatus.ACTIVE
                    || !signup.getEmailVerificationExpiresAt().isAfter(Instant.now())) {
                throw new BaseException(ErrorCode.INVALID_EMAIL_VERIFICATION);
            }
            signup.verifyEmail();
            events.publishEvent(new UserRegistered(signup.getId(), signup.getEmail(), signup.getDisplayName()));
            return;
        }

        User user = users.lockByPendingEmailVerificationHash(hash)
                .filter(account -> account.getStatus() == UserStatus.ACTIVE && account.isEmailVerified())
                .filter(account -> account.getPendingEmailVerificationExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new BaseException(ErrorCode.INVALID_EMAIL_VERIFICATION));
        if (users.findIdByNormalizedEmail(user.getPendingEmail()).isPresent()) {
            throw new BaseException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
        user.updateCredentials(user.getPendingEmail(), user.getPasswordHash());
        try {
            users.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new BaseException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
    }

    private String newVerificationToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String verificationHash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    public record AuthenticatedLogin(LoginResponse response, int tokenVersion) {}

    public AuthenticatedLogin login(LoginRequest request) {
        if (!fitsBcrypt(request.password())) throw new BaseException(ErrorCode.INVALID_CREDENTIALS);
        User user = users.findByNormalizedEmail(normalize(request.email())).orElse(null);
        String hash = user == null ? dummyPasswordHash : user.getPasswordHash();
        if (!passwords.matches(request.password(), hash) || user == null || user.getStatus() != UserStatus.ACTIVE) {
            throw new BaseException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!user.isEmailVerified()) throw new BaseException(ErrorCode.EMAIL_VERIFICATION_REQUIRED);
        return new AuthenticatedLogin(tokens.issue(user, mapper.toResponse(user)), user.getTokenVersion());
    }

    @Transactional
    public UserResponse rename(UUID id, String name, String fullName, String email, String currentPassword, String newPassword) {
        User user = users.lockProfile(id).filter(account -> account.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new BaseException(ErrorCode.AUTH_REQUIRED));
        String address = email == null ? normalize(user.getEmail()) : normalize(email);
        boolean changeEmail = !address.equals(normalize(user.getEmail()));
        if (changeEmail || newPassword != null) {
            if (address.isBlank()
                    || (newPassword != null && (newPassword.isBlank() || newPassword.length() < 8 || !fitsBcrypt(newPassword)))) {
                throw new BaseException(ErrorCode.VALIDATION_FAILED);
            }
            if (currentPassword == null || !fitsBcrypt(currentPassword)
                    || !passwords.matches(currentPassword, user.getPasswordHash())) {
                throw new BaseException(ErrorCode.CURRENT_PASSWORD_INCORRECT);
            }
        }
        Instant now = Instant.now();
        if (changeEmail) {
            if (users.findIdByNormalizedEmail(address).isPresent()) {
                throw new BaseException(ErrorCode.EMAIL_ALREADY_EXISTS);
            }
            Instant previousExpiry = user.getPendingEmailVerificationExpiresAt();
            if (previousExpiry != null && previousExpiry.isAfter(now.plus(VERIFICATION_LIFETIME).minusSeconds(60))) {
                throw new BaseException(ErrorCode.EMAIL_VERIFICATION_RECENTLY_SENT);
            }
        }
        if (newPassword != null) user.updateCredentials(user.getEmail(), passwords.encode(newPassword));
        user.rename(name);
        if (fullName != null) user.changeFullName(fullName);
        if (changeEmail) {
            String token = newVerificationToken();
            user.requestEmailChange(address, verificationHash(token), now.plus(VERIFICATION_LIFETIME));
            users.flush();
            emailService.sendVerification(address, token);
        }
        return mapper.toResponse(user);
    }

    public UserResponse me(UUID id) {
        return users.findById(id)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .filter(User::isEmailVerified)
                .map(mapper::toResponse)
                .orElseThrow(() -> new BaseException(ErrorCode.AUTH_REQUIRED));
    }

    @Transactional
    public void changePassword(UUID id, String currentPassword, String newPassword) {
        User user = users.lockProfile(id)
                .filter(account -> account.getStatus() == UserStatus.ACTIVE)
                .filter(User::isEmailVerified)
                .orElseThrow(() -> new BaseException(ErrorCode.AUTH_REQUIRED));
        if (currentPassword == null || !fitsBcrypt(currentPassword)
                || !passwords.matches(currentPassword, user.getPasswordHash())) {
            throw new BaseException(ErrorCode.CURRENT_PASSWORD_INCORRECT);
        }
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 8 || !fitsBcrypt(newPassword)) {
            throw new BaseException(ErrorCode.VALIDATION_FAILED);
        }

        user.updateCredentials(user.getEmail(), passwords.encode(newPassword));
        users.flush();
    }

    public PageData<UserResponse> searchAdminUsers(String keyword, UserRole role, UserStatus status, Pageable pageable) {
        Pageable safe = sanitizeAdminPage(pageable);
        return PageData.from(users.findAll(UserSpecification.adminSearch(keyword, role, status), safe)
                .map(mapper::toResponse));
    }

    @Transactional
    public UserResponse updateAdminUserStatus(UUID id, UserStatus status) {
        List<User> activeAdmins = status != UserStatus.ACTIVE
                && users.findRoleById(id).orElse(null) == UserRole.ADMIN
                ? users.lockActiveAdmins() : List.of();
        User user = users.lockProfile(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        if (user.getRole() == UserRole.ADMIN && user.getStatus() == UserStatus.ACTIVE
                && status != UserStatus.ACTIVE && activeAdmins.stream().noneMatch(admin -> !admin.getId().equals(id))) {
            throw new BaseException(ErrorCode.LAST_ACTIVE_ADMIN);
        }
        user.changeStatus(status);
        users.flush();
        return mapper.toResponse(user);
    }

    @Transactional
    public void logout(UUID id, int tokenVersion) {
        users.revokeTokens(id, tokenVersion);
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    private Pageable sanitizeAdminPage(Pageable pageable) {
        if (pageable.getPageNumber() < 0 || pageable.getPageSize() < 1) {
            throw new BaseException(ErrorCode.INVALID_PAGINATION);
        }
        List<Sort.Order> orders = pageable.getSort().stream()
                .filter(order -> ADMIN_SORT_FIELDS.contains(order.getProperty())).toList();
        Sort sort = orders.isEmpty() ? Sort.by(Sort.Direction.DESC, "createdAt") : Sort.by(orders);
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), ADMIN_MAX_PAGE_SIZE), sort);
    }
}
