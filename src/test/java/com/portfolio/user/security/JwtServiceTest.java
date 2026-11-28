package com.portfolio.user.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.user.entity.User;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "test-only-256-bit-secret-key-for-unit-and-integration-tests-12345";

    @Test
    void shouldGenerateAndValidateJwtToken() {
        JwtService jwtService = new JwtService(SECRET, 3600000L);
        User user = new User(10L, "Investor", "investor@example.com", "hashed", LocalDateTime.now());
        UserPrincipal principal = new UserPrincipal(user);

        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractEmail(token)).isEqualTo("investor@example.com");
        assertThat(jwtService.extractUserId(token)).isEqualTo(10L);
        assertThat(jwtService.isTokenValid(token, principal)).isTrue();
    }

    @Test
    void shouldRejectTamperedOrExpiredToken() {
        JwtService jwtService = new JwtService(SECRET, -1000L);
        User user = new User(10L, "Investor", "investor@example.com", "hashed", LocalDateTime.now());
        UserPrincipal principal = new UserPrincipal(user);

        String expiredToken = jwtService.generateToken(user);

        assertThat(jwtService.isTokenValid(expiredToken, principal)).isFalse();
        assertThat(jwtService.isTokenValid("not.a.jwt", principal)).isFalse();
    }

    @Test
    void shouldRejectShortJwtSecret() {
        assertThatThrownBy(() -> new JwtService("short-secret", 3600000L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
