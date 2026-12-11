package auto.parto.api;

import auto.parto.config.ApiErrorResponseWriter;
import auto.parto.config.SecurityConfig;
import auto.parto.config.filter.RateLimitWebFilter;
import auto.parto.dto.mobile.MobileBootstrap;
import auto.parto.dto.mobile.MobileSession;
import auto.parto.persistence.MobileIdentityRecord;
import auto.parto.security.CanonicalPrincipal;
import auto.parto.security.mobile.*;
import auto.parto.service.RateLimitService;
import auto.parto.utils.JwtTokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import java.time.Instant;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@WebFluxTest(controllers = MobileAuthController.class, properties = "auth.mobile.enabled=true")
@Import({SecurityConfig.class, ApiErrorResponseWriter.class, MobileAuthExceptionHandler.class, RateLimitWebFilter.class})
class MobileAuthControllerTest {
    @Autowired WebTestClient client;
    @MockitoBean MobileIdentityService identities;
    @MockitoBean JwtTokenGenerator tokens;
    @MockitoBean RateLimitService limits;
    private final UUID id = UUID.randomUUID();
    private final MobileIdentityRecord unassigned = new MobileIdentityRecord(id, "key", "UNASSIGNED", "ACTIVE", false, 0);
    private UsernamePasswordAuthenticationToken authentication;

    @BeforeEach void setup() {
        when(limits.isAllowed(anyString(), anyInt(), any())).thenReturn(Mono.just(true));
        var principal = new CanonicalPrincipal(id.toString(), id + "@mobile.invalid", "ROLE_UNASSIGNED");
        authentication = new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities());
        authentication.setDetails(new MobileSessionDetails("sess_test"));
        when(tokens.validateToken("canonical")).thenReturn(true);
        when(tokens.getAuthentication("canonical")).thenReturn(authentication);
        when(identities.authenticate(any())).thenReturn(Mono.just(unassigned));
        when(identities.bootstrap(any())).thenReturn(Mono.just(MobileBootstrap.from(unassigned)));
    }

    @Test void exchangeVerifiesProviderCredentialAndReturnsCanonicalBootstrap() {
        when(identities.exchange("provider")).thenReturn(Mono.just(new MobileSession("canonical", Instant.now().plusSeconds(60), MobileBootstrap.from(unassigned))));
        client.post().uri("/auth/mobile/exchange").header("Authorization", "Bearer provider")
                .bodyValue(java.util.Map.of("clerkId", "user_other", "role", "ADMIN"))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.accessToken").isEqualTo("canonical")
                .jsonPath("$.profile.role").isEqualTo("UNASSIGNED").jsonPath("$.profile.onboardingCompleted").isEqualTo(false);
        verify(tokens, never()).validateToken("provider");
    }

    @Test void missingAndInvalidProviderCredentialsHaveSafe401() {
        client.post().uri("/auth/mobile/exchange").exchange().expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.code").isEqualTo("AUTHENTICATION_FAILED");
        when(identities.exchange("bad")).thenReturn(Mono.error(ClerkIdentityVerifier.unauthorized()));
        client.post().uri("/auth/mobile/exchange").header("Authorization", "Bearer bad").exchange()
                .expectStatus().isUnauthorized().expectBody().jsonPath("$.message").isEqualTo("Authentication failed");
    }

    @Test void providerOutageReturnsSafe503AndAuthRateLimitStillApplies() {
        when(identities.exchange("provider")).thenReturn(Mono.error(ClerkIdentityVerifier.unavailable()));
        client.post().uri("/auth/mobile/exchange").header("Authorization", "Bearer provider").exchange()
                .expectStatus().isEqualTo(503).expectBody().jsonPath("$.code").isEqualTo("DEPENDENCY_UNAVAILABLE");
        when(limits.isAllowed(anyString(), anyInt(), any())).thenReturn(Mono.just(false));
        client.post().uri("/auth/mobile/exchange").exchange().expectStatus().isEqualTo(429);
    }

    @Test void bootstrapRequiresCanonicalMobileSessionAndBlocksUnassignedGenericRoutes() {
        client.get().uri("/api/v1/mobile/me").exchange().expectStatus().isUnauthorized();
        client.get().uri("/api/v1/mobile/me").header("Authorization", "Bearer canonical").exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.publicId").isEqualTo(id.toString());
        // Even authenticated-only legacy routes cannot be used by the bootstrap principal.
        client.get().uri("/api/v1/notifications/preferences").header("Authorization", "Bearer canonical").exchange()
                .expectStatus().isForbidden();
    }

    @Test void revokedSessionAndRequiredDependencyFailureDenyProtectedRequests() {
        when(identities.authenticate(any())).thenReturn(Mono.error(ClerkIdentityVerifier.unauthorized()));
        client.get().uri("/api/v1/mobile/me").header("Authorization", "Bearer canonical").exchange().expectStatus().isUnauthorized();
        when(identities.authenticate(any())).thenReturn(Mono.error(ClerkIdentityVerifier.unavailable()));
        client.get().uri("/api/v1/mobile/me").header("Authorization", "Bearer canonical").exchange()
                .expectStatus().isEqualTo(503).expectBody().jsonPath("$.code").isEqualTo("DEPENDENCY_UNAVAILABLE");
    }

    @Test void suspendedIdentityCanReadBootstrapButCannotEnterOnboarding() {
        var suspended = new MobileIdentityRecord(id, "key", "UNASSIGNED", "LOCKED", false, 0);
        when(identities.authenticate(any())).thenReturn(Mono.just(suspended));
        when(identities.bootstrap(any())).thenReturn(Mono.just(MobileBootstrap.from(suspended)));
        client.get().uri("/api/v1/mobile/me").header("Authorization", "Bearer canonical").exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.suspended").isEqualTo(true);
        client.patch().uri("/api/v1/mobile/me/profile").header("Authorization", "Bearer canonical").exchange()
                .expectStatus().isForbidden();
    }
}
