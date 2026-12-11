package auto.parto.security.mobile;

import auto.parto.api.MobileAuthController;
import auto.parto.config.ApiErrorResponseWriter;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestControllerAdvice(assignableTypes = MobileAuthController.class)
@Order(-1)
public class MobileAuthExceptionHandler {
    private final ApiErrorResponseWriter errors;
    public MobileAuthExceptionHandler(ApiErrorResponseWriter errors) { this.errors = errors; }
    @ExceptionHandler(ResponseStatusException.class)
    public Mono<Void> handle(ResponseStatusException failure, ServerWebExchange exchange) {
        HttpStatus status = HttpStatus.valueOf(failure.getStatusCode().value());
        String code = switch (status) {
            case UNAUTHORIZED -> "AUTHENTICATION_FAILED";
            case FORBIDDEN -> "ACCESS_DENIED";
            case SERVICE_UNAVAILABLE -> "DEPENDENCY_UNAVAILABLE";
            default -> "INTERNAL_ERROR";
        };
        return errors.write(exchange, status, code, status == HttpStatus.SERVICE_UNAVAILABLE
                ? "Authentication temporarily unavailable" : "Authentication failed");
    }
}
