package auto.parto.api;

import auto.parto.config.ApiErrorResponseWriter;
import auto.parto.config.SecurityConfig;
import auto.parto.config.filter.RateLimitWebFilter;
import auto.parto.dto.mobile.MobileStoreOwner;
import auto.parto.dto.mobile.MobileStorePublic;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@WebFluxTest(controllers = MobileStoreController.class, properties = "auth.mobile.enabled=true")
@Import({SecurityConfig.class, ApiErrorResponseWriter.class, MobileAuthExceptionHandler.class,
        RateLimitWebFilter.class})
class MobileStoreControllerTest {
    @Autowired WebTestClient client;
    @MockitoBean MobileIdentityService identities;
    @MockitoBean MobileStoreService stores;
    @MockitoBean JwtTokenGenerator tokens;
    @MockitoBean RateLimitService limits;
    private final UUID id = UUID.randomUUID();
    private MobileIdentityRecord seller;

    @BeforeEach void setup() {
        seller = new MobileIdentityRecord(id, "provider", "SELLER", "ACTIVE", false, 0);
        var principal = new CanonicalPrincipal(id.toString(), id + "@mobile.invalid", "ROLE_SELLER");
        var authentication = new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities());
        authentication.setDetails(new MobileSessionDetails("session"));
        when(tokens.validateToken("canonical")).thenReturn(true);
        when(tokens.getAuthentication("canonical")).thenReturn(authentication);
        when(identities.authenticate(any())).thenReturn(Mono.just(seller));
        when(limits.isAllowed(anyString(), anyInt(), any())).thenReturn(Mono.just(true));
        when(stores.mine(any())).thenReturn(Mono.just(owner(null, null, false, 0)));
        when(stores.update(any(), anyString(), any())).thenReturn(Mono.just(owner("Store", "Address", true, 1)));
        when(stores.publicStore(any(), eq(id))).thenReturn(Mono.just(new MobileStorePublic(id, "Store", "Address",
                new BigDecimal("33.5"), new BigDecimal("-7.6"), null, null, false, null, null)));
    }

    @Test void allowsAuthenticatedIncompleteSellerToReadAndSaveOnlyTheirStoreOnboardingStep() {
        client.get().uri("/api/v1/mobile/me/store").header("Authorization", "Bearer canonical")
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.storeCompleted").isEqualTo(false);
        client.patch().uri("/api/v1/mobile/me/store")
                .header("Authorization", "Bearer canonical").header("Idempotency-Key", "store-key")
                .bodyValue(java.util.Map.of("storeName", "Store", "storeAddress", "Address", "expectedVersion", 0))
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.storeCompleted").isEqualTo(true);
        verify(stores).mine(any());
        verify(stores).update(any(), eq("store-key"), any());
    }

    @Test void returnsStableNullPlaceholdersInAuthenticatedPublicProjection() {
        when(identities.authenticate(any())).thenReturn(Mono.just(
                new MobileIdentityRecord(id, "provider", "BUYER", "ACTIVE", true, 0)));
        client.get().uri("/api/v1/mobile/stores/" + id).header("Authorization", "Bearer canonical")
                .exchange().expectStatus().isOk().expectBody().jsonPath("$.ratingAggregate").isEmpty()
                .jsonPath("$.sellerOfferSummary").isEmpty().jsonPath("$.isStoreAvailable").isEqualTo(false);
        verify(stores).publicStore(any(), eq(id));
    }

    @Test void deniesUnauthenticatedOwnerAndPublicReads() {
        client.get().uri("/api/v1/mobile/me/store").exchange().expectStatus().isUnauthorized();
        client.get().uri("/api/v1/mobile/stores/" + id).exchange().expectStatus().isUnauthorized();
        verify(stores, never()).mine(any());
        verify(stores, never()).publicStore(any(), any());
    }

    @Test void rejectsUnknownFieldsMalformedTypesAndMissingIdempotencyKey() {
        client.patch().uri("/api/v1/mobile/me/store").header("Authorization", "Bearer canonical")
                .header("Idempotency-Key", "key")
                .bodyValue(java.util.Map.of("storeName", "Store", "expectedVersion", "zero"))
                .exchange().expectStatus().isBadRequest();
        client.patch().uri("/api/v1/mobile/me/store").header("Authorization", "Bearer canonical")
                .header("Idempotency-Key", "key")
                .bodyValue(java.util.Map.of("expectedVersion", 0, "role", "ADMIN"))
                .exchange().expectStatus().isBadRequest();
        client.patch().uri("/api/v1/mobile/me/store").header("Authorization", "Bearer canonical")
                .bodyValue(java.util.Map.of("expectedVersion", 0)).exchange().expectStatus().isBadRequest();
        verify(stores, never()).update(any(), anyString(), any());
    }

    @Test void filtersSuspendedOwnerBeforeStoreReadsAndMapsNotFoundSafely() {
        when(identities.authenticate(any())).thenReturn(Mono.just(
                new MobileIdentityRecord(id, "provider", "SELLER", "LOCKED", false, 0)));
        client.get().uri("/api/v1/mobile/me/store").header("Authorization", "Bearer canonical")
                .exchange().expectStatus().isForbidden();
        when(identities.authenticate(any())).thenReturn(Mono.just(
                new MobileIdentityRecord(id, "provider", "BUYER", "ACTIVE", true, 0)));
        when(stores.publicStore(any(), eq(id))).thenReturn(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND)));
        client.get().uri("/api/v1/mobile/stores/" + id).header("Authorization", "Bearer canonical")
                .exchange().expectStatus().isNotFound().expectBody().jsonPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test void mapsStoreConflictsAndDependencyFailuresToSafeMessages() {
        when(stores.mine(any())).thenReturn(Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "database detail")));
        client.get().uri("/api/v1/mobile/me/store").header("Authorization", "Bearer canonical")
                .exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT).expectBody()
                .jsonPath("$.message").isEqualTo("Store version or request key conflicts");
        when(stores.mine(any())).thenReturn(Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "database detail")));
        client.get().uri("/api/v1/mobile/me/store").header("Authorization", "Bearer canonical")
                .exchange().expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE).expectBody()
                .jsonPath("$.message").isEqualTo("Store temporarily unavailable");
    }

    private MobileStoreOwner owner(String name, String address, boolean complete, long version) {
        return new MobileStoreOwner(id, name, address, null, null, null, null, true, complete, version);
    }
}
