package com.ehub.service.support;

import com.ehub.dto.support.SupportRequestResponse;
import com.ehub.entity.support.SupportRequest;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.support.SupportRequestMapper;
import com.ehub.repository.support.SupportRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.REQUIRES_NEW)
public class SupportEmailState {
    private final SupportRequestRepository requests;
    private final SupportRequestMapper mapper;

    // Commit the claim before contacting SMTP, so no database lock is held during network I/O.
    public Optional<SupportRequest> claimDue(UUID id) {
        Instant now = Instant.now();
        var due = requests.lockById(id).filter(request -> request.isEmailDue(now));
        due.ifPresent(request -> request.startEmail(now));
        return due;
    }

    public SupportRequest claimManual(UUID id, int expectedAttempts) {
        SupportRequest request = lock(id);
        if (!request.canResend(expectedAttempts)) {
            throw new BaseException(ErrorCode.SUPPORT_EMAIL_CONFLICT);
        }
        request.startEmail(Instant.now());
        return request;
    }

    public SupportRequestResponse finish(SupportRequest attempt, boolean accepted, boolean retryable) {
        SupportRequest request = lock(attempt.getId());
        if (request.getEmailAttempts() == attempt.getEmailAttempts()) {
            if (accepted) request.emailAccepted();
            else request.emailFailed(Instant.now(), retryable);
        }
        return mapper.toResponse(request);
    }

    private SupportRequest lock(UUID id) {
        return requests.lockById(id).orElseThrow(() -> new BaseException(ErrorCode.SUPPORT_REQUEST_NOT_FOUND));
    }
}
