package auto.parto.api;

import auto.parto.dto.mobile.MobileBootstrap;
import auto.parto.dto.mobile.MobileLanguageWrite;
import auto.parto.dto.mobile.MobileProfileWrite;
import auto.parto.security.mobile.MobileProfileService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/mobile/me")
@ConditionalOnProperty(prefix = "auth.mobile", name = "enabled", havingValue = "true")
public class MobileProfileController {
    private final MobileProfileService profiles;
    public MobileProfileController(MobileProfileService profiles) { this.profiles = profiles; }

    @PatchMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Save the owned profile or complete the profile onboarding step")
    public Mono<MobileBootstrap> update(Authentication authentication, @RequestHeader("Idempotency-Key") String key,
                                        @Valid @RequestBody MobileProfileWrite request) {
        return profiles.update(authentication, key, request);
    }

    @PatchMapping("/language")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Set the current user's preferred English, French or Arabic language")
    public Mono<MobileBootstrap> language(Authentication authentication, @RequestHeader("Idempotency-Key") String key,
                                          @Valid @RequestBody MobileLanguageWrite request) {
        return profiles.language(authentication, key, request);
    }
}
