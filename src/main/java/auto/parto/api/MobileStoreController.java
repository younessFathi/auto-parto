package auto.parto.api;

import auto.parto.dto.mobile.MobileStoreOwner;
import auto.parto.dto.mobile.MobileStorePublic;
import auto.parto.dto.mobile.MobileStoreWrite;
import auto.parto.security.mobile.MobileStoreService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/mobile")
@ConditionalOnProperty(prefix = "auth.mobile", name = "enabled", havingValue = "true")
public class MobileStoreController {
    private final MobileStoreService stores;

    public MobileStoreController(MobileStoreService stores) {
        this.stores = stores;
    }

    @GetMapping("/me/store")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Read the authenticated seller's store draft or completed store")
    public Mono<MobileStoreOwner> mine(Authentication authentication) {
        return stores.mine(authentication);
    }

    @PatchMapping("/me/store")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update the authenticated seller's store with optimistic versioning")
    public Mono<MobileStoreOwner> update(Authentication authentication,
                                         @RequestHeader("Idempotency-Key") String idempotencyKey,
                                         @Valid @RequestBody MobileStoreWrite request) {
        return stores.update(authentication, idempotencyKey, request);
    }

    @GetMapping("/stores/{sellerPublicId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Read an authenticated mobile user's public-safe seller store view")
    public Mono<MobileStorePublic> publicStore(Authentication authentication,
                                               @PathVariable UUID sellerPublicId) {
        return stores.publicStore(authentication, sellerPublicId);
    }
}
