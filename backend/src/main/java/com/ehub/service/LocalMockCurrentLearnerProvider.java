package com.ehub.service;

import com.ehub.dto.LearnerContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Profile("local")
public class LocalMockCurrentLearnerProvider implements CurrentLearnerProvider {
    public static final UUID LOCAL_LEARNER_ID =
            UUID.fromString("00000000-0000-4000-8000-000000000001");

    @Override
    public LearnerContext getCurrentLearner() {
        return LearnerContext.builder()
                .userId(LOCAL_LEARNER_ID)
                .role("LEARNER")
                .status("ACTIVE")
                .build();
    }
}
