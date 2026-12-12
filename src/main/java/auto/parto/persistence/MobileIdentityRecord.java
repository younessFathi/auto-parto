package auto.parto.persistence;

import java.util.UUID;

public record MobileIdentityRecord(UUID publicId, String providerKey, String role, String status,
                                   boolean onboardingCompleted, long version, String displayName,
                                   String phoneNumber, String preferredLanguage, String onboardingRole,
                                   boolean profileCompleted, boolean storeCompleted,
                                   UUID avatarPublicId, String avatarContentType) {
    public MobileIdentityRecord(UUID publicId, String providerKey, String role, String status,
                                boolean onboardingCompleted, long version) {
        this(publicId, providerKey, role, status, onboardingCompleted, version, "", null, "en",
                "UNASSIGNED".equals(role) ? null : role, onboardingCompleted,
                onboardingCompleted && "SELLER".equals(role), null, null);
    }
    @Override public String toString() { return "MobileIdentityRecord[redacted]"; }
}
