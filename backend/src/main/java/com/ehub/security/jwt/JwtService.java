package com.ehub.security.jwt;

import com.ehub.dto.user.LoginResponse;
import com.ehub.dto.user.UserResponse;
import com.ehub.entity.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class JwtService {
    public static final String ISSUER = "ehub";
    public static final String VERSION_CLAIM = "tokenVersion";
    private static final long EXPIRES_IN_SECONDS = 900;

    private final JwtEncoder encoder;

    public LoginResponse issue(User user, UserResponse response) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(EXPIRES_IN_SECONDS))
                .claim(VERSION_CLAIM, user.getTokenVersion())
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new LoginResponse(token, "Bearer", EXPIRES_IN_SECONDS, response);
    }
}
