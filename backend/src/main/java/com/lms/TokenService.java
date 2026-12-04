package com.lms;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/** Issues signed JWT access tokens. Verification is done by Spring Security's resource server. */
@Service
class TokenService {
    private final JwtEncoder encoder;
    private final Duration timeToLive;

    TokenService(JwtEncoder encoder, @Value("${app.auth.token-ttl-minutes:480}") long ttlMinutes) {
        this.encoder = encoder;
        this.timeToLive = Duration.ofMinutes(ttlMinutes);
    }

    String issue(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("gu-lms")
                .subject(String.valueOf(user.getId()))
                .issuedAt(now)
                .expiresAt(now.plus(timeToLive))
                .claim("role", user.getRole().name())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
