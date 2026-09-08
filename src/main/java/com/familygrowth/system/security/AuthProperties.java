package com.familygrowth.system.security;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;
@ConfigurationProperties("children-assistantor.auth")
public record AuthProperties(String jwtSecret, Duration accessTtl, Duration refreshTtl) {
    public AuthProperties { accessTtl = accessTtl == null ? Duration.ofMinutes(15) : accessTtl; refreshTtl = refreshTtl == null ? Duration.ofDays(30) : refreshTtl; }
}
