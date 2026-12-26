package com.ehub.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.payos")
public record PayosProperties(boolean enabled, String clientId, String apiKey, String checksumKey, String payoutChecksumKey,
                              String returnUrl, String cancelUrl) {}
