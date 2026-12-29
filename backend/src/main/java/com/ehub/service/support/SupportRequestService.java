package com.ehub.service.support;

import com.ehub.common.PageData;
import com.ehub.dto.support.SupportRequestInput;
import com.ehub.dto.support.SupportRequestResponse;
import com.ehub.entity.support.SupportRequest;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.support.SupportRequestMapper;
import com.ehub.repository.support.SupportRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupportRequestService {
    private static final int MAX_PAGE_SIZE = 100;
    private final SupportRequestRepository requests;
    private final SupportRequestMapper mapper;
    private final ApplicationEventPublisher events;

    @Transactional
    public SupportRequestResponse submit(SupportRequestInput input) {
        SupportRequest request = requests.saveAndFlush(new SupportRequest(
                input.name(), input.email(), input.topic(), input.message()));
        events.publishEvent(new SupportRequestSubmitted(request.getId()));
        return mapper.toResponse(request);
    }

    public PageData<SupportRequestResponse> list(boolean unreadOnly, int page, int size) {
        Pageable pageable = pageable(page, size);
        var result = unreadOnly
                ? requests.findByReadAtIsNullOrderByCreatedAtDescIdDesc(pageable)
                : requests.findAllByOrderByCreatedAtDescIdDesc(pageable);
        return PageData.from(result.map(mapper::toResponse));
    }

    @Transactional
    public SupportRequestResponse markRead(java.util.UUID id) {
        SupportRequest request = requests.lockById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.SUPPORT_REQUEST_NOT_FOUND));
        request.markRead(Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
        requests.flush();
        return mapper.toResponse(request);
    }

    private Pageable pageable(int page, int size) {
        if (page < 0 || size < 1) throw new BaseException(ErrorCode.INVALID_PAGINATION);
        return PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    }
}
