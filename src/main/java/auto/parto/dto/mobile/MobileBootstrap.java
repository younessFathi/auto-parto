package auto.parto.dto.mobile;

import auto.parto.persistence.MobileIdentityRecord;
import java.util.UUID;

public record MobileBootstrap(UUID publicId, String role, String displayName, String preferredLanguage,
                              boolean onboardingCompleted, boolean suspended, long version) {
    public static MobileBootstrap from(MobileIdentityRecord user) {
        return new MobileBootstrap(user.publicId(), user.role(), "", "en", user.onboardingCompleted(),
                !"ACTIVE".equals(user.status()), user.version());
    }
}
