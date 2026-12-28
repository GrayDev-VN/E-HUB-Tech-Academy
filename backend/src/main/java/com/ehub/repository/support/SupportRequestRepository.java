package com.ehub.repository.support;

import com.ehub.entity.support.SupportRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, UUID> {
    Page<SupportRequest> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    Page<SupportRequest> findByReadAtIsNullOrderByCreatedAtDescIdDesc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from SupportRequest request where request.id = :id")
    Optional<SupportRequest> lockById(@Param("id") UUID id);
}
