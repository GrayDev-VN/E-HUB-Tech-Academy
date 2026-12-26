package com.ehub.service.user;

import com.ehub.dto.user.UserResponse;
import com.ehub.entity.user.UserStatus;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.user.UserMapper;
import com.ehub.repository.user.UserRepository;
import com.ehub.service.media.MediaFileValidator;
import com.ehub.service.media.MinioMediaStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;

@Service
@RequiredArgsConstructor
public class AvatarService {
    private static final String PREFIX = "/api/v1/avatars/";
    private final UserRepository users;
    private final UserMapper mapper;
    private final MediaFileValidator validator;
    private final MinioMediaStorageService storage;
    private final TransactionTemplate transactionTemplate;

    public UserResponse replace(UUID owner, MultipartFile file) {
        validator.validateAvatarImage(file);
        String expectedMime = file.getContentType() == null
                ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        try (var stream = file.getInputStream(); var input = ImageIO.createImageInputStream(stream)) {
            if (input == null) throw new BaseException(ErrorCode.INVALID_AVATAR_FILE);
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new BaseException(ErrorCode.INVALID_AVATAR_FILE);
            var reader = readers.next();
            try {
                reader.setInput(input);
                String mime = "image/" + reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!mime.equals(expectedMime) || (long) reader.getWidth(0) * reader.getHeight(0) > 16_000_000L) {
                    throw new BaseException(ErrorCode.INVALID_AVATAR_FILE);
                }
                reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException error) {
            if (error instanceof BaseException base) throw base;
            throw new BaseException(ErrorCode.INVALID_AVATAR_FILE);
        }

        if (users.findById(owner).filter(u -> u.getStatus() == UserStatus.ACTIVE).isEmpty()) {
            throw new BaseException(ErrorCode.AUTH_REQUIRED);
        }

        String path = owner + "/" + UUID.randomUUID();
        String key = "avatars/" + path;
        storage.upload(key, file);

        try {
            return transactionTemplate.execute(status -> {
                var user = users.lockProfile(owner).filter(u -> u.getStatus() == UserStatus.ACTIVE)
                        .orElseThrow(() -> new BaseException(ErrorCode.AUTH_REQUIRED));
                String previous = user.getAvatarUrl();
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        if (previous != null && previous.startsWith(PREFIX + owner + "/")) {
                            storage.deleteQuietly("avatars/" + previous.substring(PREFIX.length()));
                        }
                    }
                });
                user.changeAvatar(PREFIX + path);
                return mapper.toResponse(user);
            });
        } catch (RuntimeException error) {
            storage.deleteQuietly(key);
            throw error;
        }
    }

    public String imageUrl(UUID owner, UUID version) {
        String path = owner + "/" + version;
        return users.findById(owner)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .filter(u -> (PREFIX + path).equals(u.getAvatarUrl()))
                .map(u -> storage.thumbnailUrl("avatars/" + path))
                .orElse(null);
    }
}
