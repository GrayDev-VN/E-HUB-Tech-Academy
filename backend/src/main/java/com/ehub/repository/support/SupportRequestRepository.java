package com.ehub.repository.support;

import com.ehub.entity.support.SupportRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, UUID> {
    Page<SupportRequest> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    Page<SupportRequest> findByReadAtIsNullOrderByCreatedAtDescIdDesc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from SupportRequest request where request.id = :id")
    Optional<SupportRequest> lockById(@Param("id") UUID id);

    @Query("select r.id from SupportRequest r where r.emailNextAttemptAt <= :now order by r.emailNextAttemptAt")
    List<UUID> dueEmailIds(@Param("now") Instant now, Pageable pageable);

    // A crash after SMTP acceptance is ambiguous. Do not send a second copy automatically.
    @Modifying
    @Transactional
    @Query(value = "update support_requests set email_status = 'UNKNOWN' "
            + "where email_status = 'SENDING' and email_last_attempt_at < :cutoff", nativeQuery = true)
    int recoverInterruptedEmails(@Param("cutoff") Instant cutoff);
}
