package auto.parto.config;

import auto.parto.utils.JwtTokenGenerator;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Optional;

@Slf4j
public class JwtTokenAuthenticationFilter implements WebFilter {
    public static final String HEADER_PREFIX = "Bearer ";
    private final JwtTokenGenerator jwtTokenGenerator;
    private final ApiErrorResponseWriter errorResponseWriter;
    private final int managementPort;
    private final java.util.function.Supplier<auto.parto.security.mobile.MobileIdentityService> mobileIdentities;

    public JwtTokenAuthenticationFilter(JwtTokenGenerator jwtTokenGenerator, ApiErrorResponseWriter errorResponseWriter){
        this(jwtTokenGenerator, errorResponseWriter, 0);
    }

    public JwtTokenAuthenticationFilter(JwtTokenGenerator jwtTokenGenerator, ApiErrorResponseWriter errorResponseWriter,
                                        int managementPort){
        this(jwtTokenGenerator, errorResponseWriter, managementPort, () -> null);
    }

    public JwtTokenAuthenticationFilter(JwtTokenGenerator jwtTokenGenerator, ApiErrorResponseWriter errorResponseWriter,
                                       int managementPort,
                                       java.util.function.Supplier<auto.parto.security.mobile.MobileIdentityService> mobileIdentities) {
        this.mobileIdentities = mobileIdentities;
        this.jwtTokenGenerator = jwtTokenGenerator;
        this.errorResponseWriter = errorResponseWriter;
        this.managementPort = managementPort;
    }

    @NotNull
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, @NotNull WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        if (isPublicEndpoint(path) || isPrivateManagementMetrics(exchange, path)) {
            return chain.filter(exchange);
        }

        String token = resolveToken(exchange.getRequest());
        if (token == null) {
            log.warn("Missing authentication token for protected endpoint: {}", path);
            return errorResponseWriter.write(exchange, HttpStatus.UNAUTHORIZED,
                    "AUTHENTICATION_REQUIRED", "Authentication required");
        }

        try {
            if (this.jwtTokenGenerator.validateToken(token)) {
                Authentication authentication = this.jwtTokenGenerator.getAuthentication(token);
                if (authentication.getDetails() instanceof auto.parto.security.mobile.MobileSessionDetails) {
                    return authenticateMobile(exchange, chain, authentication);
                }
                log.debug("Authentication successful");
                return chain.filter(exchange)
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));
            }
        } catch (RuntimeException exception) {
            log.warn("Rejected token with invalid canonical claims for path: {}", path);
        }

        log.warn("Invalid or expired token for path: {}", path);
        return errorResponseWriter.write(exchange, HttpStatus.UNAUTHORIZED,
                "AUTHENTICATION_FAILED", "Authentication failed");
    }

    private Mono<Void> authenticateMobile(ServerWebExchange exchange, WebFilterChain chain, Authentication authentication) {
        var identities = mobileIdentities.get();
        if (identities == null) return errorResponseWriter.write(exchange, HttpStatus.UNAUTHORIZED,
                "AUTHENTICATION_FAILED", "Authentication failed");
        return identities.authenticate(authentication)
                .onErrorResume(error -> {
                    HttpStatus status = error instanceof org.springframework.web.server.ResponseStatusException response
                            ? HttpStatus.valueOf(response.getStatusCode().value()) : HttpStatus.SERVICE_UNAVAILABLE;
                    String code = status == HttpStatus.UNAUTHORIZED ? "AUTHENTICATION_FAILED"
                            : status == HttpStatus.FORBIDDEN ? "ACCESS_DENIED" : "DEPENDENCY_UNAVAILABLE";
                    return errorResponseWriter.write(exchange, status, code,
                            status == HttpStatus.SERVICE_UNAVAILABLE ? "Authentication temporarily unavailable" : "Authentication failed")
                            .then(Mono.empty());
                })
                .flatMap(user -> {
                    String path = exchange.getRequest().getPath().value();
                    String method = exchange.getRequest().getMethod().name();
                    boolean bootstrap = "GET".equals(method) && "/api/v1/mobile/me".equals(path);
                    boolean storeDraftRead = "GET".equals(method) && "/api/v1/mobile/me/store".equals(path);
                    boolean onboarding = "PATCH".equals(method) && ("/api/v1/mobile/me/profile".equals(path)
                            || "/api/v1/mobile/me/language".equals(path)
                            || "/api/v1/mobile/me/store".equals(path));
                    if ((!"ACTIVE".equals(user.status()) && !bootstrap)
                            || ((!user.onboardingCompleted() || "UNASSIGNED".equals(user.role())) && !bootstrap && !onboarding && !storeDraftRead)) {
                        return errorResponseWriter.write(exchange, HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Access denied");
                    }
                    return chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));
                });
    }

    private boolean isPrivateManagementMetrics(ServerWebExchange exchange, String path) {
        return path.equals("/actuator/prometheus") && managementPort > 0
                && Optional.ofNullable(exchange.getRequest().getLocalAddress())
                .map(address -> address.getPort() == managementPort).orElse(false);
    }

    private boolean isPublicEndpoint(String path) {
        return path.startsWith("/auth/")
                || path.equals("/.well-known/jwks.json")
                || path.equals("/actuator/health")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/webjars")
                || path.startsWith("/actuator/health/");
    }

    private String resolveToken(ServerHttpRequest request) {
        String bearerToken = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith(HEADER_PREFIX)) {
            return bearerToken.substring(7);
        }
        return null;
    }

}
