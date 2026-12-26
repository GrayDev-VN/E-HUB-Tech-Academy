package com.ehub.security.jwt;

import com.ehub.dto.user.LearnerContext;
import com.ehub.service.user.CurrentLearnerProvider;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class JwtLearnerProvider implements CurrentLearnerProvider {
    @Override
    public LearnerContext getCurrentLearner() {
        if (!(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt)) {
            return null;
        }

        return LearnerContext.builder()
                .userId(UUID.fromString(jwt.getName()))
                .role(jwt.getAuthorities().stream().findFirst()
                        .map(authority -> authority.getAuthority().substring("ROLE_".length()))
                        .orElse(null))
                .status("ACTIVE")
                .build();
    }
}
