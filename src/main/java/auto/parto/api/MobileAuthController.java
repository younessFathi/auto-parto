package auto.parto.api;

import auto.parto.dto.mobile.MobileBootstrap;
import auto.parto.dto.mobile.MobileSession;
import auto.parto.security.mobile.ClerkIdentityVerifier;
import auto.parto.security.mobile.MobileIdentityService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@ConditionalOnProperty(prefix = "auth.mobile", name = "enabled", havingValue = "true")
public class MobileAuthController {
    private final MobileIdentityService identities;
    public MobileAuthController(MobileIdentityService identities) { this.identities = identities; }

    @PostMapping("/auth/mobile/exchange")
    @Operation(summary = "Exchange a verified dedicated Clerk credential for a canonical mobile session")
    public Mono<MobileSession> exchange(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() > 16391) {
            return Mono.error(ClerkIdentityVerifier.unauthorized());
        }
        return identities.exchange(authorization.substring(7));
    }

    @GetMapping("/api/v1/mobile/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Read the verified mobile session's server-owned bootstrap state")
    public Mono<MobileBootstrap> bootstrap(Authentication authentication) { return identities.bootstrap(authentication); }
}
