package auto.parto.dto.mobile;

import java.time.Instant;

public record MobileSession(String accessToken, Instant expiresAt, MobileBootstrap profile) {
    @Override public String toString() { return "MobileSession[redacted]"; }
}
