package auto.parto.api;

import auto.parto.config.ApiErrorResponseWriter;
import auto.parto.config.SecurityConfig;
import auto.parto.dto.mobile.MobileSession;
import auto.parto.persistence.MobileIdentityRepository;
import auto.parto.persistence.MobileProfileRepository;
import auto.parto.persistence.MobileStoreRepository;
import auto.parto.security.mobile.ClerkIdentityVerifier;
import auto.parto.security.mobile.MobileAuthExceptionHandler;
import auto.parto.security.mobile.MobileAuthProperties;
import auto.parto.security.mobile.MobileIdentityService;
import auto.parto.security.mobile.MobileProfileService;
import auto.parto.security.mobile.MobileStoreService;
import auto.parto.service.PostgresqlOfferService;
import auto.parto.service.RateLimitService;
import auto.parto.utils.JwtTokenGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.ConnectionFactoryOptions;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Mono;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static io.r2dbc.spi.ConnectionFactoryOptions.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Testcontainers
@WebFluxTest(controllers = {MobileAuthController.class, MobileProfileController.class,
        MobileStoreController.class, OfferController.class}, properties = "auth.mobile.enabled=true")
@Import({SecurityConfig.class, ApiErrorResponseWriter.class, MobileAuthExceptionHandler.class,
        JwtTokenGenerator.class, MobileSellerOfferGateIT.GateConfiguration.class})
class MobileSellerOfferGateIT {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    private static final String SUBJECT = "user_synthetic";
    private static final String SESSION = "sess_synthetic";
    private static final String PROVIDER_KEY = Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[32]);
    private static final String SIGNING_KEY = signingKey();

    @Autowired WebTestClient client;
    @Autowired JwtTokenGenerator tokens;
    @Autowired MobileIdentityRepository identities;
    @MockitoBean ClerkIdentityVerifier verifier;
    @MockitoBean PostgresqlOfferService offers;
    @MockitoBean RateLimitService limits;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("jwt.secretKey", () -> SIGNING_KEY);
        registry.add("jwt.expiration", () -> "240000");
        registry.add("jwt.signing.algorithm", () -> "HS256");
    }

    @Test
    void completedUnavailableStoreCannotCreateOffersThroughEitherAlias() {
        when(limits.isAllowed(anyString(), anyInt(), any())).thenReturn(Mono.just(true));
        when(verifier.verify("provider-credential")).thenReturn(Mono.just(
                new ClerkIdentityVerifier.VerifiedIdentity(SUBJECT, SESSION, Instant.now().plusSeconds(240))));
        when(verifier.providerKey(SUBJECT)).thenReturn(PROVIDER_KEY);
        when(verifier.activeSessionSubject(SESSION)).thenReturn(Mono.just(SUBJECT));

        MobileSession initial = exchange();
        assertThat(initial.profile().role()).isEqualTo("UNASSIGNED");
        client.patch().uri("/api/v1/mobile/me/profile")
                .header("Authorization", "Bearer " + initial.accessToken()).header("Idempotency-Key", "profile")
                .bodyValue(Map.of("displayName", "Synthetic seller", "onboardingRole", "SELLER",
                        "completeOnboarding", true, "expectedVersion", initial.profile().version()))
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.role").isEqualTo("SELLER")
                .jsonPath("$.onboardingCompleted").isEqualTo(false);

        MobileSession seller = exchange();
        UUID sellerId = seller.profile().publicId();
        UUID requestId = UUID.randomUUID();
        createOffer("/api/v1/offers/requests/{id}", seller.accessToken(), requestId);

        client.patch().uri("/api/v1/mobile/me/store")
                .header("Authorization", "Bearer " + seller.accessToken()).header("Idempotency-Key", "store")
                .bodyValue(Map.of("storeName", "Synthetic store", "storeAddress", "Synthetic address",
                        "isStoreAvailable", false, "expectedVersion", 0))
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.storeCompleted").isEqualTo(true)
                .jsonPath("$.isStoreAvailable").isEqualTo(false);
        assertThat(identities.findByPublicId(sellerId).block().onboardingCompleted()).isTrue();

        MobileSession refreshed = exchange();
        assertThat(refreshed.profile().onboardingCompleted()).isTrue();
        assertThat(refreshed.profile().onboarding().storeCompleted()).isTrue();
        assertThat(tokens.getAuthentication(refreshed.accessToken()).getAuthorities())
                .extracting("authority").containsExactly("ROLE_SELLER");

        // A normal authenticated route now reaches its service, proving the onboarding filter permits the session.
        UUID offerId = UUID.randomUUID();
        when(offers.findForActor(offerId, sellerId)).thenReturn(Mono.empty());
        client.get().uri("/api/v1/offers/{id}", offerId)
                .header("Authorization", "Bearer " + refreshed.accessToken()).exchange().expectStatus().isOk();
        verify(offers).findForActor(offerId, sellerId);
        clearInvocations(offers);

        createOffer("/api/v1/offers/requests/{id}", refreshed.accessToken(), requestId);
        createOffer("/offers/requests/{id}", refreshed.accessToken(), requestId);
        verifyNoInteractions(offers);
    }

    private MobileSession exchange() {
        MobileSession session = client.post().uri("/auth/mobile/exchange")
                .header("Authorization", "Bearer provider-credential")
                .exchange().expectStatus().isOk().expectBody(MobileSession.class).returnResult().getResponseBody();
        assertThat(session).isNotNull();
        return session;
    }

    private void createOffer(String path, String token, UUID requestId) {
        client.post().uri(path, requestId).header("Authorization", "Bearer " + token)
                .bodyValue(Map.of("amountMinor", 1000, "currency", "MAD", "negotiable", true, "deliveryAmountMinor", 0))
                .exchange().expectStatus().isForbidden();
    }

    private static String signingKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @TestConfiguration
    static class GateConfiguration {
        @Bean ConnectionFactory connectionFactory() {
            return ConnectionFactories.get(ConnectionFactoryOptions.builder().option(DRIVER, "postgresql")
                    .option(HOST, POSTGRES.getHost()).option(PORT, POSTGRES.getFirstMappedPort())
                    .option(USER, POSTGRES.getUsername()).option(PASSWORD, POSTGRES.getPassword())
                    .option(DATABASE, POSTGRES.getDatabaseName()).build());
        }

        @Bean DatabaseClient databaseClient(ConnectionFactory factory) {
            Flyway.configure().dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                    .locations("classpath:db/migration").load().migrate();
            return DatabaseClient.create(factory);
        }

        @Bean TransactionalOperator transactions(ConnectionFactory factory) {
            return TransactionalOperator.create(new R2dbcTransactionManager(factory));
        }

        @Bean MobileAuthProperties mobileProperties() {
            return new MobileAuthProperties(true, "https://mobile.invalid", "test-audience", UUID.randomUUID().toString(),
                    null, null, Duration.ofSeconds(5), Duration.ofMinutes(5));
        }

        @Bean MobileIdentityRepository identities(DatabaseClient database, TransactionalOperator transactions) {
            return new MobileIdentityRepository(database, transactions);
        }

        @Bean MobileIdentityService identityService(ClerkIdentityVerifier verifier, MobileIdentityRepository identities,
                                                    JwtTokenGenerator tokens, MobileAuthProperties properties) {
            return new MobileIdentityService(verifier, identities, tokens, properties, Clock.systemUTC());
        }

        @Bean MobileProfileService profileService(MobileIdentityService identities, DatabaseClient database,
                                                  TransactionalOperator transactions, MobileAuthProperties properties,
                                                  ObjectMapper mapper) {
            return new MobileProfileService(identities, new MobileProfileRepository(database, transactions, mapper),
                    properties, mapper);
        }

        @Bean MobileStoreService storeService(MobileIdentityService identities, DatabaseClient database,
                                              TransactionalOperator transactions, MobileAuthProperties properties,
                                              ObjectMapper mapper) {
            return new MobileStoreService(identities, new MobileStoreRepository(database, transactions, mapper),
                    properties, mapper);
        }
    }
}
