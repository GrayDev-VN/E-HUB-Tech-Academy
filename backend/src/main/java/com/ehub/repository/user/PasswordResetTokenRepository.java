package com.ehub.repository.user;

import com.ehub.entity.user.PasswordResetToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {
    boolean existsByUserIdAndTokenVersionAndCreatedAtAfter(UUID userId, int tokenVersion, Instant since);

    @Query("select token.userId from PasswordResetToken token where token.tokenHash = :hash")
    Optional<UUID> findUserIdByHash(@Param("hash") String hash);

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);
}
