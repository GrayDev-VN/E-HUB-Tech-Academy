package com.ehub.service.system;

import com.ehub.dto.system.HealthResponse;
import org.springframework.stereotype.Service;

@Service
public class HealthService {
    public HealthResponse getHealth() {
        return new HealthResponse("UP");
    }
}
