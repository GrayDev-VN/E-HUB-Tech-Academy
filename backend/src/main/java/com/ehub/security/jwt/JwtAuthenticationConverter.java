package com.ehub.security.jwt;

import com.ehub.entity.user.User;
import com.ehub.entity.user.UserStatus;
import com.ehub.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationConverter implements Converter<Jwt, JwtAuthenticationToken> {
    private final UserRepository users;

    @Override
    public JwtAuthenticationToken convert(Jwt token) {
        UUID subject;
        try {
            subject = UUID.fromString(token.getSubject());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new OAuth2AuthenticationException("invalid_token");
        }
        Object version = token.getClaims().get(JwtService.VERSION_CLAIM);
        if (token.getExpiresAt() == null || token.getIssuedAt() == null || !(version instanceof Number number)) {
            throw new OAuth2AuthenticationException("invalid_token");
        }
        var user = users.findById(subject)
                .filter(account -> account.getStatus() == UserStatus.ACTIVE)
                .filter(User::isEmailVerified)
                .filter(account -> number.longValue() == account.getTokenVersion())
                .orElseThrow(() -> new OAuth2AuthenticationException("invalid_token"));

        return new JwtAuthenticationToken(token, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
    }
}
