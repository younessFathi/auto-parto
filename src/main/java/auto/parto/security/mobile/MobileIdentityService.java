package auto.parto.security.mobile;

import auto.parto.dto.mobile.MobileBootstrap;
import auto.parto.dto.mobile.MobileSession;
import auto.parto.persistence.MobileIdentityRecord;
import auto.parto.persistence.MobileIdentityRepository;
import auto.parto.security.CanonicalPrincipal;
import auto.parto.utils.JwtTokenGenerator;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public final class MobileIdentityService {
    private final ClerkIdentityVerifier verifier;
    private final MobileIdentityRepository identities;
    private final JwtTokenGenerator tokens;
    private final MobileAuthProperties properties;
    private final Clock clock;

    public MobileIdentityService(ClerkIdentityVerifier verifier, MobileIdentityRepository identities,
                                 JwtTokenGenerator tokens, MobileAuthProperties properties, Clock clock) {
        this.verifier = verifier; this.identities = identities; this.tokens = tokens;
        this.properties = properties; this.clock = clock;
    }

    public Mono<MobileSession> exchange(String token) {
        return verifier.verify(token).flatMap(identity -> identities.resolveOrCreate(verifier.providerKey(identity.subject())).timeout(properties.timeout())
                .flatMap(user -> {
                    requireRole(user);
                    Instant expires = clock.instant().plus(properties.sessionTtl());
                    if (identity.expiresAt().isBefore(expires)) expires = identity.expiresAt();
                    if (!expires.isAfter(clock.instant())) return Mono.error(ClerkIdentityVerifier.unauthorized());
                    return Mono.just(new MobileSession(tokens.generateMobileToken(user.publicId(), user.role(),
                            identity.sessionId(), expires), expires, MobileBootstrap.from(user)));
                })).onErrorMap(MobileIdentityService::safeFailure);
    }

    public Mono<MobileIdentityRecord> authenticate(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof CanonicalPrincipal principal)
                || !(authentication.getDetails() instanceof MobileSessionDetails details)) {
            return Mono.error(ClerkIdentityVerifier.unauthorized());
        }
        return Mono.defer(() -> identities.findByPublicId(UUID.fromString(principal.getId()))).timeout(properties.timeout())
                .switchIfEmpty(Mono.error(ClerkIdentityVerifier.unauthorized()))
                .flatMap(user -> {
                    requireRole(user);
                    if (!("ROLE_" + user.role()).equals(principal.getRole())) return Mono.error(ClerkIdentityVerifier.unauthorized());
                    return verifier.activeSessionSubject(details.sessionId()).flatMap(subject ->
                            verifier.providerKey(subject).equals(user.providerKey())
                                    ? Mono.just(user) : Mono.error(ClerkIdentityVerifier.unauthorized()));
                }).onErrorMap(MobileIdentityService::safeFailure);
    }

    public Mono<MobileBootstrap> bootstrap(Authentication authentication) {
        return authenticate(authentication).map(MobileBootstrap::from);
    }

    private static void requireRole(MobileIdentityRecord user) {
        if (!Set.of("UNASSIGNED", "BUYER", "SELLER").contains(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Mobile role not allowed");
        }
    }

    private static Throwable safeFailure(Throwable error) {
        return error instanceof ResponseStatusException ? error : ClerkIdentityVerifier.unavailable();
    }
}
