package com.ehub.dto.support;

import com.ehub.entity.support.SupportTopic;
import com.ehub.entity.support.SupportEmailStatus;

import java.time.Instant;
import java.util.UUID;

public record SupportRequestResponse(
        UUID id,
        String name,
        String email,
        SupportTopic topic,
        String message,
        Instant createdAt,
        Instant readAt,
        SupportEmailStatus emailStatus,
        int emailAttempts,
        Instant emailLastAttemptAt,
        Instant emailNextAttemptAt
) {}
