package auto.parto.security.mobile;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import static org.assertj.core.api.Assertions.assertThat;

class ClerkIdentityVerifierTest {
    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");
    private final ObjectMapper mapper = new ObjectMapper();
    private KeyPair pair;
    private MutableClock clock;
    private ClerkIdentityVerifier verifier;
    private Map<String, Object> jwks;
    private String sessionStatus;
    private String sessionSubject;
    private AtomicInteger keyRequests;
    private AtomicInteger sessionRequests;
    private boolean outage;

    @BeforeEach void setup() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048); pair = generator.generateKeyPair();
        clock = new MutableClock(); sessionStatus = "active"; sessionSubject = "user_test";
        keyRequests = new AtomicInteger(); sessionRequests = new AtomicInteger(); outage = false;
        jwks = Map.of("keys", java.util.List.of(jwk("key1", pair)));
        WebClient client = WebClient.builder().exchangeFunction(request -> {
            if (request.url().getPath().endsWith("jwks.json")) {
                keyRequests.incrementAndGet();
                assertThat(request.headers().containsKey("Authorization")).isFalse();
                return response(jwks);
            }
            sessionRequests.incrementAndGet();
            assertThat(request.url().getHost()).isEqualTo("api.clerk.com");
            assertThat(request.headers().getFirst("Authorization")).isEqualTo("Bearer synthetic-secret");
            return outage ? Mono.error(new IllegalStateException("private provider payload")) : response(Map.of(
                    "id", "sess_test", "user_id", sessionSubject, "status", sessionStatus, "expire_at", NOW.plusSeconds(600).toEpochMilli()));
        }).build();
        verifier = new ClerkIdentityVerifier(properties(), client, mapper, clock);
    }

    private Mono<ClientResponse> response(Object value) {
        try { return Mono.just(ClientResponse.create(HttpStatus.OK).header("Content-Type", "application/json")
                .body(mapper.writeValueAsString(value)).build()); }
        catch (Exception error) { return Mono.error(error); }
    }

    static MobileAuthProperties properties() {
        return new MobileAuthProperties(true, "https://identity.example.test", "auto-parto", "synthetic-secret",
                null, null, Duration.ofSeconds(1), null);
    }

    private String token(String invalid, String kid, KeyPair signer) {
        var builder = Jwts.builder().issuer("issuer".equals(invalid) ? "https://wrong.example.test" : properties().issuer())
                .subject("subject".equals(invalid) ? "" : "user_test")
                .claim("sid", "sid".equals(invalid) ? "../../users" : "sess_test")
                .audience().add("audience".equals(invalid) ? "convex" : "auto-parto").and()
                .header().keyId(kid).and()
                .issuedAt(Date.from("iat".equals(invalid) ? NOW.plusSeconds(60) : NOW.minusSeconds(10)))
                .expiration(Date.from("expired".equals(invalid) ? NOW.minusSeconds(1) : NOW.plusSeconds(120)))
                .claim("unsafeMetadata", Map.of("role", "ADMIN", "onboarding_completed", true));
        if ("noexp".equals(invalid)) builder.expiration(null);
        if ("noiat".equals(invalid)) builder.issuedAt(null);
        if ("future".equals(invalid)) builder.notBefore(Date.from(NOW.plusSeconds(20)));
        if ("actor".equals(invalid)) builder.claim("act", Map.of("sub", "user_impersonator"));
        if ("pending".equals(invalid)) builder.claim("sts", "pending");
        return builder.signWith(signer.getPrivate(), Jwts.SIG.RS256).compact();
    }

    @Test void verifiesIdentityAndIgnoresEditableMetadataWhileCachingKeys() {
        String token = token("", "key1", pair);
        StepVerifier.create(Flux.range(0, 8).flatMap(i -> verifier.verify(token)))
                .thenConsumeWhile(identity -> identity.subject().equals("user_test") && identity.sessionId().equals("sess_test"))
                .verifyComplete();
        assertThat(keyRequests).hasValue(1); assertThat(sessionRequests).hasValue(8);
        assertThat(verifier.providerKey("user_test")).hasSize(43);
        assertThat(verifier.providerKey("user_other")).isNotEqualTo(verifier.providerKey("user_test"));
        var otherIssuer = new MobileAuthProperties(true, "https://another.example.test", "auto-parto", "synthetic-secret", null, null, null, null);
        assertThat(new ClerkIdentityVerifier(otherIssuer, WebClient.create(), mapper, clock).providerKey("user_test"))
                .isNotEqualTo(verifier.providerKey("user_test"));
    }

    @ParameterizedTest @ValueSource(strings = {"issuer", "audience", "subject", "sid", "expired", "noexp", "noiat", "iat", "future", "actor", "pending"})
    void rejectsInvalidSignedClaimsBeforeSessionLookup(String invalid) {
        StepVerifier.create(verifier.verify(token(invalid, "key1", pair)))
                .expectErrorSatisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(401))
                .verify();
        assertThat(sessionRequests).hasValue(0);
    }

    @Test void rejectsBadSignatureAndWrongAlgorithm() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048);
        StepVerifier.create(verifier.verify(token("", "key1", generator.generateKeyPair())))
                .expectError(ResponseStatusException.class).verify();
        String token = Jwts.builder().header().keyId("key1").and().subject("user_test")
                .signWith(Jwts.SIG.HS256.key().build()).compact();
        StepVerifier.create(verifier.verify(token)).expectError(ResponseStatusException.class).verify();
        assertThat(sessionRequests).hasValue(0);
    }

    @Test void rotatesKeysWithBoundedUnknownKeyRefresh() throws Exception {
        verifier.verify(token("", "key1", pair)).block();
        for (int i = 0; i < 5; i++) {
            StepVerifier.create(verifier.verify(token("", "unknown" + i, pair))).expectError(ResponseStatusException.class).verify();
        }
        assertThat(keyRequests).hasValue(1);
        var generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048); var rotated = generator.generateKeyPair();
        jwks = Map.of("keys", java.util.List.of(jwk("key2", rotated)));
        clock.now = NOW.plusSeconds(6);
        StepVerifier.create(verifier.verify(token("", "key2", rotated))).expectNextCount(1).verifyComplete();
        assertThat(keyRequests).hasValue(2);
    }

    @ParameterizedTest @ValueSource(strings = {"revoked", "ended", "expired", "pending"})
    void rejectsRevokedOrInactiveSession(String status) {
        sessionStatus = status;
        StepVerifier.create(verifier.verify(token("", "key1", pair)))
                .expectErrorSatisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(401)).verify();
    }

    @Test void rejectsSessionSubjectMismatchAndFailsClosedWithoutLeakingProviderFailure() {
        sessionSubject = "user_other";
        StepVerifier.create(verifier.verify(token("", "key1", pair))).expectError(ResponseStatusException.class).verify();
        sessionSubject = "user_test"; outage = true;
        StepVerifier.create(verifier.verify(token("", "key1", pair)))
                .expectErrorSatisfies(error -> {
                    assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(503);
                    assertThat(error.getMessage()).doesNotContain("private provider payload");
                }).verify();
    }

    @Test void rejectsOversizedMalformedTokensAndUnsafeConfiguration() {
        for (String token : java.util.List.of("bad", "a".repeat(17000))) {
            StepVerifier.create(verifier.verify(token)).expectError(ResponseStatusException.class).verify();
        }
        assertThat(keyRequests).hasValue(0);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new MobileAuthProperties(true,
                "http://identity.example.test", "convex", "synthetic-secret", null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test void boundsProviderLatencyAndNeverUsesStaleExpiredKeysOnFailure() {
        WebClient stalled = WebClient.builder().exchangeFunction(request -> Mono.never()).build();
        var bounded = new ClerkIdentityVerifier(properties(), stalled, mapper, clock);
        StepVerifier.create(bounded.verify(token("", "key1", pair)))
                .expectErrorSatisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(503))
                .verify(Duration.ofSeconds(3));
        verifier.verify(token("", "key1", pair)).block();
        clock.now = NOW.plusSeconds(301);
        jwks = Map.of("keys", java.util.List.of());
        StepVerifier.create(verifier.verify(token("", "key1", pair)))
                .expectErrorSatisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(503)).verify();
    }

    private static Map<String, String> jwk(String kid, KeyPair pair) {
        var key = (RSAPublicKey) pair.getPublic();
        return Map.of("kid", kid, "kty", "RSA", "alg", "RS256", "use", "sig",
                "n", unsigned(key.getModulus().toByteArray()), "e", unsigned(key.getPublicExponent().toByteArray()));
    }
    private static String unsigned(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes[0] == 0 ? java.util.Arrays.copyOfRange(bytes, 1, bytes.length) : bytes);
    }
    private static final class MutableClock extends Clock {
        private Instant now = NOW;
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
