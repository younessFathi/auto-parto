package auto.parto.security.mobile;

import auto.parto.dto.mobile.*;
import auto.parto.persistence.MobileIdentityRecord;
import auto.parto.persistence.MobileProfileRepository;
import auto.parto.security.CanonicalPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Set;
import java.util.function.UnaryOperator;

public final class MobileProfileService {
    private final MobileIdentityService identities;
    private final MobileProfileRepository profiles;
    private final MobileAuthProperties properties;
    private final ObjectMapper mapper;

    public MobileProfileService(MobileIdentityService identities, MobileProfileRepository profiles,
                                 MobileAuthProperties properties, ObjectMapper mapper) {
        this.identities = identities; this.profiles = profiles; this.properties = properties; this.mapper = mapper;
    }

    public Mono<MobileBootstrap> update(Authentication auth, String key, MobileProfileWrite request) {
        return mutate(auth, key, "MOBILE_PROFILE_UPDATE", request, request.expectedVersion(), user -> apply(user, request));
    }

    public Mono<MobileBootstrap> language(Authentication auth, String key, MobileLanguageWrite request) {
        return mutate(auth, key, "MOBILE_LANGUAGE_UPDATE", request, request.expectedVersion(), user -> {
            if (!Set.of("en", "fr", "ar").contains(request.language())) throw fail(HttpStatus.BAD_REQUEST);
            return copy(user, user.role(), user.displayName(), user.phoneNumber(), request.language(),
                    user.onboardingRole(), user.profileCompleted(), user.onboardingCompleted(), user.avatarPublicId());
        });
    }

    private Mono<MobileBootstrap> mutate(Authentication auth, String key, String operation, Object request,
                                         Long version, UnaryOperator<MobileIdentityRecord> change) {
        return Mono.defer(() -> {
            if (key == null || key.isBlank() || key.length() > 255 || version == null || version < 0 || version > 9007199254740991L) {
                return Mono.error(fail(HttpStatus.BAD_REQUEST));
            }
            final String fingerprint;
            try { fingerprint = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(mapper.writeValueAsBytes(request))); }
            catch (Exception invalid) { return Mono.error(fail(HttpStatus.BAD_REQUEST)); }
            return identities.authenticate(auth).flatMap(user -> profiles.mutate(user.publicId(),
                    ((CanonicalPrincipal) auth.getPrincipal()).getRole(), operation, key, fingerprint, version, change))
                    .timeout(properties.timeout());
        }).onErrorMap(error -> error instanceof ResponseStatusException ? error : ClerkIdentityVerifier.unavailable());
    }

    static MobileIdentityRecord apply(MobileIdentityRecord user, MobileProfileWrite request) {
        String name = request.displayName() == null ? user.displayName() : request.displayName().trim();
        if (name.length() > 255 || name.chars().anyMatch(Character::isISOControl)) throw fail(HttpStatus.BAD_REQUEST);
        String phone = request.phoneNumber() == null ? user.phoneNumber() : phone(request.phoneNumber());
        String choice = request.onboardingRole() == null ? user.onboardingRole() : request.onboardingRole();
        if (request.onboardingRole() != null) {
            if (!Set.of("BUYER", "SELLER").contains(choice)) throw fail(HttpStatus.BAD_REQUEST);
            if (!"UNASSIGNED".equals(user.role())) throw fail(HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(request.clearAvatar()) && request.avatarFilePublicId() != null) throw fail(HttpStatus.BAD_REQUEST);
        var avatar = Boolean.TRUE.equals(request.clearAvatar()) ? null
                : request.avatarFilePublicId() == null ? user.avatarPublicId() : request.avatarFilePublicId();
        boolean profile = user.profileCompleted() || Boolean.TRUE.equals(request.completeOnboarding());
        if (profile && (name.isBlank() || choice == null)) throw fail(HttpStatus.BAD_REQUEST);
        String role = profile && "UNASSIGNED".equals(user.role()) ? choice : user.role();
        boolean completed = profile && ("BUYER".equals(role) || "SELLER".equals(role) && user.storeCompleted());
        return copy(user, role, name, phone, user.preferredLanguage(), choice, profile, completed, avatar);
    }

    private static String phone(String raw) {
        if (raw.length() > 40) throw fail(HttpStatus.BAD_REQUEST);
        String normalized = raw.trim().replaceAll("[\\s()\\-]", "");
        if (normalized.isEmpty()) return null;
        if (!normalized.matches("\\+[1-9][0-9]{1,14}")) throw fail(HttpStatus.BAD_REQUEST);
        return normalized;
    }

    private static MobileIdentityRecord copy(MobileIdentityRecord user, String role, String name, String phone,
                                              String language, String choice, boolean profile, boolean completed, java.util.UUID avatar) {
        return new MobileIdentityRecord(user.publicId(), user.providerKey(), role, user.status(), completed,
                user.version(), name, phone, language, choice, profile, user.storeCompleted(), avatar, user.avatarContentType());
    }
    private static ResponseStatusException fail(HttpStatus status) { return new ResponseStatusException(status, "Profile request rejected"); }
}
