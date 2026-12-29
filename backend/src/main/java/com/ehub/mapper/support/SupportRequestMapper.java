package com.ehub.mapper.support;

import com.ehub.dto.support.SupportRequestResponse;
import com.ehub.entity.support.SupportRequest;
import org.springframework.stereotype.Component;

@Component
public class SupportRequestMapper {
    public SupportRequestResponse toResponse(SupportRequest request) {
        return new SupportRequestResponse(request.getId(), request.getName(), request.getEmail(),
                request.getTopic(), request.getMessage(), request.getCreatedAt(), request.getReadAt(),
                request.getEmailStatus(), request.getEmailAttempts(), request.getEmailLastAttemptAt(),
                request.getEmailNextAttemptAt());
    }
}
