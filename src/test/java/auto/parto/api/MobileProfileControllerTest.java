package auto.parto.api;

import auto.parto.config.ApiErrorResponseWriter;
import auto.parto.config.SecurityConfig;
import auto.parto.config.filter.RateLimitWebFilter;
import auto.parto.dto.mobile.MobileBootstrap;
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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@WebFluxTest(controllers = MobileProfileController.class, properties = "auth.mobile.enabled=true")
@Import({SecurityConfig.class, ApiErrorResponseWriter.class, MobileAuthExceptionHandler.class, RateLimitWebFilter.class})
class MobileProfileControllerTest {
    @Autowired WebTestClient client;
    @MockitoBean MobileIdentityService identities;
    @MockitoBean MobileProfileService profiles;
    @MockitoBean JwtTokenGenerator tokens;
    @MockitoBean RateLimitService limits;
    private final UUID id = UUID.randomUUID();
    private final MobileIdentityRecord user = new MobileIdentityRecord(id, "key", "UNASSIGNED", "ACTIVE", false, 0);
    @BeforeEach void setup() {
        var principal = new CanonicalPrincipal(id.toString(), id+"@mobile.invalid", "ROLE_UNASSIGNED");
        var auth = new UsernamePasswordAuthenticationToken(principal,"",principal.getAuthorities());
        auth.setDetails(new MobileSessionDetails("sess_test"));
        when(tokens.validateToken("canonical")).thenReturn(true); when(tokens.getAuthentication("canonical")).thenReturn(auth);
        when(identities.authenticate(any())).thenReturn(Mono.just(user));
        when(limits.isAllowed(anyString(),anyInt(),any())).thenReturn(Mono.just(true));
        when(profiles.update(any(),anyString(),any())).thenReturn(Mono.just(MobileBootstrap.from(user)));
        when(profiles.language(any(),anyString(),any())).thenReturn(Mono.just(MobileBootstrap.from(user)));
    }
    private WebTestClient.RequestBodySpec profile() {
        return client.patch().uri("/api/v1/mobile/me/profile?userId=foreign")
                .header("Authorization","Bearer canonical").header("Idempotency-Key","request1");
    }
    @Test void allowsOwnedDraftAndLanguageDuringUnassignedOnboarding() {
        profile().bodyValue(java.util.Map.of("displayName","Synthetic","onboardingRole","BUYER","expectedVersion",0)).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.publicId").isEqualTo(id.toString());
        client.patch().uri("/api/v1/mobile/me/language").header("Authorization","Bearer canonical")
                .header("Idempotency-Key","language1").bodyValue(java.util.Map.of("language","fr","expectedVersion",0))
                .exchange().expectStatus().isOk();
    }
    @Test void rejectsUnknownOwnerRoleStatusCompletionAndUrlFields() {
        for (String field : new String[]{"userId","clerkId","role","suspended","onboardingCompleted","storeCompleted","imageUrl"}) {
            profile().bodyValue(java.util.Map.of("displayName","Synthetic","expectedVersion",0,field,"forged"))
                    .exchange().expectStatus().isBadRequest();
        }
        verify(profiles,never()).update(any(),anyString(),any());
    }
    @Test void rejectsMissingVersionKeyBadRoleAndUnsupportedLanguage() {
        profile().bodyValue(java.util.Map.of("displayName","Synthetic")).exchange().expectStatus().isBadRequest();
        profile().bodyValue(java.util.Map.of("onboardingRole","ADMIN","expectedVersion",0)).exchange().expectStatus().isBadRequest();
        client.patch().uri("/api/v1/mobile/me/profile").header("Authorization","Bearer canonical")
                .bodyValue(java.util.Map.of("expectedVersion",0)).exchange().expectStatus().isBadRequest();
        client.patch().uri("/api/v1/mobile/me/language").header("Authorization","Bearer canonical").header("Idempotency-Key","key")
                .bodyValue(java.util.Map.of("language","de","expectedVersion",0)).exchange().expectStatus().isBadRequest();
    }
    @Test void rejectsInvalidJsonTypesAndDecodesCanonicalAvatarUuid() {
        profile().bodyValue(java.util.Map.of("expectedVersion",0.5)).exchange().expectStatus().isBadRequest();
        profile().bodyValue(java.util.Map.of("expectedVersion",0,"completeOnboarding","true")).exchange().expectStatus().isBadRequest();
        profile().bodyValue(java.util.Map.of("expectedVersion",0,"avatarFilePublicId","not-a-uuid")).exchange().expectStatus().isBadRequest();
        UUID file = UUID.randomUUID();
        profile().bodyValue(java.util.Map.of("expectedVersion",0,"avatarFilePublicId",file.toString())).exchange().expectStatus().isOk();
        verify(profiles).update(any(),eq("request1"),argThat(request -> file.equals(request.avatarFilePublicId())));
    }

    @Test void deniesAnonymousAndSuspendedWrites() {
        client.patch().uri("/api/v1/mobile/me/profile").bodyValue(java.util.Map.of("expectedVersion",0)).exchange().expectStatus().isUnauthorized();
        when(identities.authenticate(any())).thenReturn(Mono.just(new MobileIdentityRecord(id,"key","UNASSIGNED","LOCKED",false,0)));
        profile().bodyValue(java.util.Map.of("expectedVersion",0)).exchange().expectStatus().isForbidden();
        verify(profiles,never()).update(any(),anyString(),any());
    }
    @Test void mapsConflictsAndDependenciesToSafeErrors() {
        when(profiles.update(any(),anyString(),any())).thenReturn(Mono.error(new ResponseStatusException(HttpStatus.CONFLICT,"private payload")));
        profile().bodyValue(java.util.Map.of("expectedVersion",0)).exchange().expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("CONFLICT").jsonPath("$.message").isEqualTo("Profile version or request key conflicts");
        when(profiles.update(any(),anyString(),any())).thenReturn(Mono.error(ClerkIdentityVerifier.unavailable()));
        profile().bodyValue(java.util.Map.of("expectedVersion",0)).exchange().expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.code").isEqualTo("DEPENDENCY_UNAVAILABLE");
    }
}
