package auto.parto.security.mobile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public final class ClerkIdentityVerifier {
    private final MobileAuthProperties properties;
    private final WebClient client;
    private final ObjectMapper mapper;
    private final Clock clock;
    private Map<String, RSAPublicKey> cachedKeys = Map.of();
    private Instant expiresAt = Instant.MIN;
    private Instant nextRefresh = Instant.MIN;
    private Mono<Map<String, RSAPublicKey>> refresh;

    public ClerkIdentityVerifier(MobileAuthProperties properties, WebClient client, ObjectMapper mapper, Clock clock) {
        this.properties = properties; this.client = client; this.mapper = mapper; this.clock = clock;
    }

    public record VerifiedIdentity(String subject, String sessionId, Instant expiresAt) {
        @Override public String toString() { return "VerifiedIdentity[redacted]"; }
    }

    public Mono<VerifiedIdentity> verify(String token) {
        return Mono.defer(() -> {
            final String kid;
            try {
                if (token == null || token.length() > 16384) throw unauthorized();
                String[] parts = token.split("\\.", -1);
                if (parts.length != 3 || parts[0].length() > 2048) throw unauthorized();
                JsonNode header = mapper.readTree(Base64.getUrlDecoder().decode(parts[0]));
                kid = header.path("kid").asText();
                if (!"RS256".equals(header.path("alg").asText()) || kid.isBlank() || kid.length() > 128) throw unauthorized();
            } catch (Exception invalid) { return Mono.error(unauthorized()); }
            return keys(kid).map(keys -> {
                try {
                    RSAPublicKey key = keys.get(kid);
                    if (key == null) throw unauthorized();
                    Claims claims = Jwts.parser().verifyWith(key).requireIssuer(properties.issuer())
                            .requireAudience(properties.audience()).clock(() -> java.util.Date.from(clock.instant()))
                            .build().parseSignedClaims(token).getPayload();
                    String subject = claims.getSubject();
                    String sid = claims.get("sid", String.class);
                    Instant now = clock.instant();
                    if (!validSubject(subject) || !validSession(sid) || claims.getExpiration() == null
                            || !claims.getExpiration().toInstant().isAfter(now) || claims.getIssuedAt() == null
                            || claims.getIssuedAt().toInstant().isAfter(now.plusSeconds(5))
                            || claims.containsKey("act") || "pending".equals(claims.get("sts"))) throw unauthorized();
                    return new VerifiedIdentity(subject, sid, claims.getExpiration().toInstant());
                } catch (Exception invalid) { throw unauthorized(); }
            }).flatMap(identity -> requireActiveSession(identity.sessionId(), identity.subject()).thenReturn(identity));
        });
    }

    public String providerKey(String subject) {
        if (!validSubject(subject)) throw unauthorized();
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(
                    (properties.issuer() + "\n" + subject).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException("SHA-256 unavailable"); }
    }

    public Mono<String> activeSessionSubject(String sid) {
        if (!validSession(sid)) return Mono.error(unauthorized());
        // Fixed backend origin: unverified JWT URLs can never redirect the secret or select a host.
        return getJson("https://api.clerk.com/v1/sessions/" + sid, true)
                .map(session -> {
                    String subject = session.path("user_id").asText();
                    long expireAt = session.path("expire_at").asLong(0);
                    if (!sid.equals(session.path("id").asText()) || !"active".equals(session.path("status").asText())
                            || !validSubject(subject) || expireAt <= clock.millis() || !session.path("actor").isNull()
                                && !session.path("actor").isMissingNode()) throw unauthorized();
                    return subject;
                });
    }

    private Mono<Void> requireActiveSession(String sid, String subject) {
        return activeSessionSubject(sid).flatMap(actual -> actual.equals(subject)
                ? Mono.empty() : Mono.error(unauthorized()));
    }

    private synchronized Mono<Map<String, RSAPublicKey>> keys(String kid) {
        Instant now = clock.instant();
        if (expiresAt.isAfter(now) && cachedKeys.containsKey(kid)) return Mono.just(cachedKeys);
        if (refresh != null) return refresh;
        if (nextRefresh.isAfter(now)) return expiresAt.isAfter(now)
                ? Mono.just(cachedKeys) : Mono.error(unavailable());
        nextRefresh = now.plus(properties.refreshCooldown());
        refresh = getJson(properties.issuer() + "/.well-known/jwks.json", false).map(this::readKeys)
                .doOnNext(keys -> { synchronized (this) {
                    cachedKeys = keys; expiresAt = clock.instant().plus(properties.keyCacheTtl());
                } })
                .doFinally(signal -> clearRefresh()).cache();
        return refresh;
    }

    private synchronized void clearRefresh() { refresh = null; }

    private Map<String, RSAPublicKey> readKeys(JsonNode document) {
        try {
            JsonNode keys = document.path("keys");
            if (!keys.isArray() || keys.isEmpty() || keys.size() > 16) throw unavailable();
            Map<String, RSAPublicKey> result = new HashMap<>();
            for (JsonNode key : keys) {
                if (!"RSA".equals(key.path("kty").asText()) || !"sig".equals(key.path("use").asText("sig"))
                        || !"RS256".equals(key.path("alg").asText("RS256"))) continue;
                String kid = key.path("kid").asText();
                String n = key.path("n").asText(); String e = key.path("e").asText();
                if (kid.isBlank() || kid.length() > 128 || n.length() > 1400 || e.length() > 12) throw unavailable();
                var spec = new RSAPublicKeySpec(new BigInteger(1, Base64.getUrlDecoder().decode(n)),
                        new BigInteger(1, Base64.getUrlDecoder().decode(e)));
                if (spec.getModulus().bitLength() < 2048 || spec.getModulus().bitLength() > 8192) throw unavailable();
                if (result.put(kid, (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec)) != null) throw unavailable();
            }
            if (result.isEmpty()) throw unavailable();
            return Map.copyOf(result);
        } catch (Exception invalid) { throw unavailable(); }
    }

    private Mono<JsonNode> getJson(String uri, boolean authenticated) {
        var request = client.get().uri(uri);
        if (authenticated) request.headers(headers -> headers.setBearerAuth(properties.secretKey()));
        return request.exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) return response.bodyToMono(JsonNode.class);
                    return response.releaseBody().then(Mono.error(authenticated && response.statusCode().value() == 404
                            ? unauthorized() : unavailable()));
                }).switchIfEmpty(Mono.error(unavailable())).timeout(properties.timeout())
                .onErrorMap(error -> error instanceof ResponseStatusException ? error : unavailable());
    }

    private static boolean validSubject(String value) { return value != null && value.matches("user_[A-Za-z0-9_]{1,250}"); }
    private static boolean validSession(String value) { return value != null && value.matches("sess_[A-Za-z0-9_]{1,250}"); }
    public static ResponseStatusException unauthorized() { return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication failed"); }
    public static ResponseStatusException unavailable() { return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Mobile authentication unavailable"); }
}
