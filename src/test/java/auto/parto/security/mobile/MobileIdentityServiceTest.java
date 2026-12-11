package auto.parto.security.mobile;

import auto.parto.persistence.MobileIdentityRecord;
import auto.parto.persistence.MobileIdentityRepository;
import auto.parto.security.CanonicalPrincipal;
import auto.parto.utils.JwtTokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MobileIdentityServiceTest {
    private final ClerkIdentityVerifier verifier = mock(ClerkIdentityVerifier.class);
    private final MobileIdentityRepository repository = mock(MobileIdentityRepository.class);
    private final JwtTokenGenerator tokens = new JwtTokenGenerator();
    private final UUID id = UUID.randomUUID();
    private MobileIdentityService service;

    @BeforeEach void setup() {
        ReflectionTestUtils.setField(tokens, "secretKey", Base64.getEncoder().encodeToString(new byte[32]));
        ReflectionTestUtils.setField(tokens, "expirationTime", 60000L);
        service = new MobileIdentityService(verifier, repository, tokens, ClerkIdentityVerifierTest.properties(), Clock.systemUTC());
        when(verifier.providerKey("user_test")).thenReturn("provider-key");
    }
    private MobileIdentityRecord user(String role, String status) {
        return new MobileIdentityRecord(id, "provider-key", role, status, !"UNASSIGNED".equals(role), 0);
    }
    private void exchangeIdentity(MobileIdentityRecord user) {
        when(verifier.verify("credential")).thenReturn(Mono.just(new ClerkIdentityVerifier.VerifiedIdentity("user_test", "sess_test", Instant.now().plusSeconds(60))));
        when(repository.resolveOrCreate("provider-key")).thenReturn(Mono.just(user));
    }

    @Test void issuesCanonicalUnassignedBootstrapAndPreservesRepeatedIdentity() {
        exchangeIdentity(user("UNASSIGNED", "ACTIVE"));
        var first = service.exchange("credential").block(); var repeated = service.exchange("credential").block();
        assertThat(first.profile().publicId()).isEqualTo(repeated.profile().publicId());
        assertThat(first.profile().onboardingCompleted()).isFalse();
        assertThat(first.expiresAt()).isBefore(Instant.now().plusSeconds(61));
        var authentication = tokens.getAuthentication(first.accessToken());
        assertThat(authentication.getPrincipal()).isEqualTo(new CanonicalPrincipal(id.toString(), id + "@mobile.invalid", "ROLE_UNASSIGNED"));
        assertThat(authentication.getDetails()).isEqualTo(new MobileSessionDetails("sess_test"));
        assertThat(first.toString()).doesNotContain(first.accessToken());
    }

    @Test void reloadsAssignedRoleAndSuspensionForBootstrap() {
        exchangeIdentity(user("SELLER", "LOCKED"));
        var session = service.exchange("credential").block();
        when(repository.findByPublicId(id)).thenReturn(Mono.just(user("SELLER", "LOCKED")));
        when(verifier.activeSessionSubject("sess_test")).thenReturn(Mono.just("user_test"));
        StepVerifier.create(service.bootstrap(tokens.getAuthentication(session.accessToken())))
                .assertNext(profile -> assertThat(profile.suspended()).isTrue()).verifyComplete();
    }

    @Test void refusesProviderAdminIdentityAndSafeDatabaseFailure() {
        exchangeIdentity(user("ADMIN", "ACTIVE"));
        StepVerifier.create(service.exchange("credential")).expectErrorSatisfies(error ->
                assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN)).verify();
        when(repository.resolveOrCreate("provider-key")).thenReturn(Mono.error(new IllegalStateException("private database values")));
        StepVerifier.create(service.exchange("credential")).expectErrorSatisfies(error -> {
            assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(503);
            assertThat(error.getMessage()).doesNotContain("private database");
        }).verify();
    }

    @Test void refusesChangedRoleDeletedIdentityRevokedAndForeignProviderSession() {
        exchangeIdentity(user("BUYER", "ACTIVE")); var session = service.exchange("credential").block();
        var auth = tokens.getAuthentication(session.accessToken());
        when(repository.findByPublicId(id)).thenReturn(Mono.just(user("SELLER", "ACTIVE")));
        StepVerifier.create(service.authenticate(auth)).expectError(ResponseStatusException.class).verify();
        when(repository.findByPublicId(id)).thenReturn(Mono.empty());
        StepVerifier.create(service.authenticate(auth)).expectError(ResponseStatusException.class).verify();
        when(repository.findByPublicId(id)).thenReturn(Mono.just(user("BUYER", "ACTIVE")));
        when(verifier.activeSessionSubject("sess_test")).thenReturn(Mono.error(ClerkIdentityVerifier.unauthorized()));
        StepVerifier.create(service.authenticate(auth)).expectError(ResponseStatusException.class).verify();
        when(verifier.activeSessionSubject("sess_test")).thenReturn(Mono.just("user_other"));
        when(verifier.providerKey("user_other")).thenReturn("foreign-key");
        StepVerifier.create(service.authenticate(auth)).expectError(ResponseStatusException.class).verify();
    }

    @Test void refusesNonMobileCanonicalSessionAndInvalidJwtRoles() {
        var principal = new CanonicalPrincipal(id.toString(), "synthetic@example.test", "ROLE_ADMIN");
        StepVerifier.create(service.authenticate(new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities())))
                .expectError(ResponseStatusException.class).verify();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> tokens.generateMobileToken(id, "ADMIN", "sess_test", Instant.now().plusSeconds(30)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repository);
    }
}
