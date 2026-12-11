package auto.parto.security.mobile;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("auth.mobile")
public record MobileAuthProperties(boolean enabled, String issuer, String audience, String secretKey,
                                   Duration keyCacheTtl, Duration refreshCooldown, Duration timeout,
                                   Duration sessionTtl) {
    public MobileAuthProperties {
        audience = audience == null ? "auto-parto" : audience;
        keyCacheTtl = bounded(keyCacheTtl, Duration.ofMinutes(5), Duration.ofSeconds(1), Duration.ofMinutes(10));
        refreshCooldown = bounded(refreshCooldown, Duration.ofSeconds(5), Duration.ofSeconds(1), Duration.ofMinutes(1));
        timeout = bounded(timeout, Duration.ofSeconds(3), Duration.ofMillis(100), Duration.ofSeconds(5));
        sessionTtl = bounded(sessionTtl, Duration.ofMinutes(5), Duration.ofSeconds(1), Duration.ofMinutes(5));
        if (enabled) {
            URI uri;
            try { uri = URI.create(issuer == null ? "" : issuer); }
            catch (IllegalArgumentException invalid) { throw new IllegalArgumentException("Invalid mobile identity issuer"); }
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getQuery() != null || uri.getFragment() != null || !uri.getPath().isEmpty()
                    || audience.isBlank() || audience.length() > 128 || "convex".equals(audience)
                    || secretKey == null || secretKey.isBlank() || secretKey.length() > 1024
                    || secretKey.chars().anyMatch(value -> value < 33 || value > 126)) {
                throw new IllegalArgumentException("Mobile identity requires an HTTPS issuer origin, dedicated audience and backend secret");
            }
        }
    }

    private static Duration bounded(Duration value, Duration fallback, Duration min, Duration max) {
        Duration result = value == null ? fallback : value;
        if (result.compareTo(min) < 0 || result.compareTo(max) > 0) {
            throw new IllegalArgumentException("Mobile authentication duration is outside its safe bounds");
        }
        return result;
    }

    @Override public String toString() { return "MobileAuthProperties[enabled=" + enabled + "]"; }
}
