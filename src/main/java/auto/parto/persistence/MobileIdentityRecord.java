package auto.parto.persistence;

import java.util.UUID;

public record MobileIdentityRecord(UUID publicId, String providerKey, String role, String status,
                                   boolean onboardingCompleted, long version) {
    @Override public String toString() { return "MobileIdentityRecord[redacted]"; }
}
