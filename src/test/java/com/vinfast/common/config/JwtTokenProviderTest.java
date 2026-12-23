package com.vinfast.common.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(
                jwtTokenProvider,
                "jwtSecret",
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970"
        );
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpirationMs", 900_000L);
    }

    @Test
    void generateValidateAndExtractUsername() {
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "admin",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );

        String token = jwtTokenProvider.generateToken(auth);

        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUsernameFromToken(token)).isEqualTo("admin");
    }

    @Test
    void validateTokenReturnsFalseForMalformedToken() {
        assertThat(jwtTokenProvider.validateToken("invalid.jwt.token")).isFalse();
    }

    @Test
    void validateTokenReturnsFalseForExpiredToken() {
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpirationMs", -1_000L);
        Authentication auth = new UsernamePasswordAuthenticationToken(
                "client",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_CLIENT"))
        );

        String expiredToken = jwtTokenProvider.generateToken(auth);

        assertThat(jwtTokenProvider.validateToken(expiredToken)).isFalse();
    }
}
