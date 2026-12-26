package com.ehub.repository.support;

import com.ehub.entity.support.SupportRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, UUID> {
    Page<SupportRequest> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

    Page<SupportRequest> findByReadAtIsNullOrderByCreatedAtDescIdDesc(Pageable pageable);
}
