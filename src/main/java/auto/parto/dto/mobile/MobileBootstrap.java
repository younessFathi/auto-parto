package auto.parto.dto.mobile;

import auto.parto.persistence.MobileIdentityRecord;
import java.util.List;
import java.util.UUID;

public record MobileBootstrap(UUID publicId, String role, String displayName, String preferredLanguage,
                              boolean onboardingCompleted, boolean suspended, long version,
                              String phoneNumber, Avatar avatar, Onboarding onboarding) {
    public record Avatar(UUID publicId, String purpose, String state, String contentType) {}
    public record Onboarding(String selectedRole, boolean profileCompleted, boolean storeCompleted,
                             List<String> requiredSteps) {}

    public static MobileBootstrap from(MobileIdentityRecord user) {
        List<String> steps = !user.profileCompleted() ? List.of("PROFILE")
                : "SELLER".equals(user.role()) && !user.storeCompleted() ? List.of("STORE") : List.of();
        return new MobileBootstrap(user.publicId(), user.role(), user.displayName(), user.preferredLanguage(),
                user.onboardingCompleted(), !"ACTIVE".equals(user.status()), user.version(), user.phoneNumber(),
                user.avatarPublicId() == null ? null : new Avatar(user.avatarPublicId(), "AVATAR", "ACTIVE", user.avatarContentType()),
                new Onboarding(user.onboardingRole(), user.profileCompleted(), user.storeCompleted(), steps));
    }
    @Override public String toString() { return "MobileBootstrap[redacted]"; }
}
