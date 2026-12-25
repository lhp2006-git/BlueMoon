package com.bluemoon.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private static final String TEST_SECRET =
            "dGVzdC1qd3Qtc2VjcmV0LWtleS1mb3ItYmx1ZW1vb24tdW5pdC10ZXN0cy1vbmx5LTIwMjY=";

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(TEST_SECRET, 60_000L, 300_000L, "bluemoon-test");
        jwtTokenProvider = new JwtTokenProvider(properties);
    }

    @Test
    void generateAndValidateAccessToken_shouldExtractSubjectUserIdJtiAndRoles() {
        String token = jwtTokenProvider.generateAccessToken(42L, "manager@bluemoon.vn", List.of("MANAGER", "ACCOUNTANT"));

        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtTokenProvider.extractSubject(token)).isEqualTo("manager@bluemoon.vn");
        assertThat(jwtTokenProvider.extractJti(token)).isNotBlank();
        assertThat(jwtTokenProvider.extractRoles(token)).containsExactly("MANAGER", "ACCOUNTANT");
    }

    @Test
    void validateToken_shouldReturnFalseForExpiredToken() {
        JwtProperties expiredProps = new JwtProperties(TEST_SECRET, -1_000L, 300_000L, "bluemoon-test");
        JwtTokenProvider expiredProvider = new JwtTokenProvider(expiredProps);

        String expiredToken = expiredProvider.generateAccessToken(1L, "user@bluemoon.vn", List.of("RESIDENT"));

        assertThat(jwtTokenProvider.validateToken(expiredToken)).isFalse();
    }

    @Test
    void validateToken_shouldReturnFalseForMalformedToken() {
        assertThat(jwtTokenProvider.validateToken("not.a.valid.jwt")).isFalse();
    }

    @Test
    void validateToken_shouldRejectDifferentIssuer() {
        JwtTokenProvider otherIssuer = new JwtTokenProvider(
                new JwtProperties(TEST_SECRET, 60_000L, 300_000L, "other-issuer"));
        String token = otherIssuer.generateAccessToken(1L, "user@bluemoon.vn", List.of("RESIDENT"));

        assertThat(jwtTokenProvider.validateToken(token)).isFalse();
    }
}
