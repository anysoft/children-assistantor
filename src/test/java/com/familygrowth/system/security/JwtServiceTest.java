package com.familygrowth.system.security;

import com.familygrowth.common.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {
    private static final String SECRET = "test-only-secret-with-more-than-thirty-two-bytes";

    @Test void createsAndParsesToken() {
        JwtService service = new JwtService(new AuthProperties(SECRET, Duration.ofMinutes(5), Duration.ofDays(1)));
        String token = service.createAccessToken(new CurrentUser(42L, "parent", Set.of("AUDITOR")));
        assertThat(service.parseUserId(token)).isEqualTo(42L);
        assertThat(service.expiresInSeconds()).isEqualTo(300);
    }

    @Test void rejectsExpiredToken() throws Exception {
        JwtService service = new JwtService(new AuthProperties(SECRET, Duration.ofMillis(1), Duration.ofDays(1)));
        String token = service.createAccessToken(new CurrentUser(42L, "parent", Set.of()));
        Thread.sleep(10);
        assertThatThrownBy(() -> service.parseUserId(token)).isInstanceOf(UnauthorizedException.class);
    }

    @Test void refusesWeakSigningSecret() {
        JwtService service = new JwtService(new AuthProperties("too-short", Duration.ofMinutes(1), Duration.ofDays(1)));
        assertThatThrownBy(() -> service.createAccessToken(new CurrentUser(1L, "u", Set.of())))
                .isInstanceOf(IllegalStateException.class);
    }
}
