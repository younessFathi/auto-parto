package auto.parto.security.mobile;

import auto.parto.api.MobileAuthController;
import auto.parto.api.MobileProfileController;
import auto.parto.api.MobileStoreController;
import auto.parto.config.ApiErrorResponseWriter;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestControllerAdvice(assignableTypes = {MobileAuthController.class, MobileProfileController.class, MobileStoreController.class})
@Order(-1)
public class MobileAuthExceptionHandler {
    private final ApiErrorResponseWriter errors;
    public MobileAuthExceptionHandler(ApiErrorResponseWriter errors) { this.errors = errors; }
    @ExceptionHandler(org.springframework.web.server.ServerWebInputException.class)
    public Mono<Void> invalidInput(org.springframework.web.server.ServerWebInputException failure, ServerWebExchange exchange) {
        String message = isStoreRequest(exchange) ? "Invalid store request" : "Invalid profile request";
        return errors.write(exchange, HttpStatus.BAD_REQUEST, "INVALID_REQUEST", message);
    }
    @ExceptionHandler(ResponseStatusException.class)
    public Mono<Void> handle(ResponseStatusException failure, ServerWebExchange exchange) {
        HttpStatus status = HttpStatus.valueOf(failure.getStatusCode().value());
        String code = switch (status) {
            case BAD_REQUEST -> "INVALID_REQUEST";
            case CONFLICT -> "CONFLICT";
            case NOT_FOUND -> "NOT_FOUND";
            case UNAUTHORIZED -> "AUTHENTICATION_FAILED";
            case FORBIDDEN -> "ACCESS_DENIED";
            case SERVICE_UNAVAILABLE -> "DEPENDENCY_UNAVAILABLE";
            default -> "INTERNAL_ERROR";
        };
        String message = switch (status) {
            case BAD_REQUEST -> isStoreRequest(exchange) ? "Invalid store request" : "Invalid profile request";
            case NOT_FOUND -> "Store not found";
            case CONFLICT -> isStoreRequest(exchange)
                    ? "Store version or request key conflicts" : "Profile version or request key conflicts";
            case FORBIDDEN -> "Access denied";
            case SERVICE_UNAVAILABLE -> isStoreRequest(exchange)
                    ? "Store temporarily unavailable" : "Authentication temporarily unavailable";
            default -> "Authentication failed";
        };
        return errors.write(exchange, status, code, message);
    }

    private static boolean isStoreRequest(ServerWebExchange exchange) {
        return exchange.getRequest().getPath().value().startsWith("/api/v1/mobile/me/store")
                || exchange.getRequest().getPath().value().startsWith("/api/v1/mobile/stores/");
    }
}
