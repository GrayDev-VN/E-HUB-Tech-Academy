package com.ehub.repository.user;

import com.ehub.entity.user.User;
import com.ehub.entity.user.UserRole;
import com.ehub.entity.user.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    @Query("select u from User u where lower(u.email) = :email")
    Optional<User> findByNormalizedEmail(@Param("email") String email);

    @Query("select u.id from User u where lower(u.email) = :email")
    Optional<UUID> findIdByNormalizedEmail(@Param("email") String email);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.emailVerificationHash = :hash")
    Optional<User> lockByEmailVerificationHash(@Param("hash") String hash);

    @Query("""
            select u from User u
            where (:keyword is null or lower(u.email) like lower(concat('%', :keyword, '%'))
                   or lower(u.displayName) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(u.fullName, '')) like lower(concat('%', :keyword, '%')))
              and (:role is null or u.role = :role)
              and (:status is null or u.status = :status)
            """)
    Page<User> searchUsers(@Param("keyword") String keyword,
                           @Param("role") UserRole role,
                           @Param("status") UserStatus status,
                           Pageable pageable);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.role = com.ehub.entity.user.UserRole.ADMIN and u.status = com.ehub.entity.user.UserStatus.ACTIVE order by u.id")
    java.util.List<User> lockActiveAdmins();

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockProfile(@Param("id") UUID id);

    @Modifying
    @Query("""
            update User u
            set u.tokenVersion = u.tokenVersion + 1, u.updatedAt = CURRENT_TIMESTAMP
            where u.id = :id and u.tokenVersion = :version
            """)
    int revokeTokens(@Param("id") UUID id, @Param("version") int version);
}
