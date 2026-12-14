package auto.parto.security.mobile;

import auto.parto.dto.mobile.MobileStoreOwner;
import auto.parto.dto.mobile.MobileStorePublic;
import auto.parto.dto.mobile.MobileStoreWrite;
import auto.parto.persistence.MobileStoreRecord;
import auto.parto.persistence.MobileStoreRepository;
import auto.parto.security.CanonicalPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Objects;

public final class MobileStoreService {
    private final MobileIdentityService identities;
    private final MobileStoreRepository stores;
    private final MobileAuthProperties properties;
    private final ObjectMapper mapper;

    public MobileStoreService(MobileIdentityService identities, MobileStoreRepository stores,
                              MobileAuthProperties properties, ObjectMapper mapper) {
        this.identities = identities;
        this.stores = stores;
        this.properties = properties;
        this.mapper = mapper;
    }

    public Mono<MobileStoreOwner> mine(Authentication authentication) {
        return identities.authenticate(authentication).flatMap(user -> {
            requireActiveSeller(user.role(), user.status());
            return stores.findOwned(user.publicId()).map(MobileStoreService::toOwner)
                    .switchIfEmpty(Mono.error(failure(HttpStatus.NOT_FOUND)));
        }).timeout(properties.timeout()).onErrorMap(MobileStoreService::safeFailure);
    }

    public Mono<MobileStorePublic> publicStore(Authentication authentication, java.util.UUID sellerPublicId) {
        return identities.authenticate(authentication).flatMap(actor -> {
            if (!"ACTIVE".equals(actor.status())) return Mono.error(failure(HttpStatus.FORBIDDEN));
            if (!actor.onboardingCompleted()) return Mono.error(failure(HttpStatus.FORBIDDEN));
            return stores.findPublic(sellerPublicId).map(MobileStorePublic::from);
        }).timeout(properties.timeout()).onErrorMap(MobileStoreService::safeFailure);
    }

    public Mono<MobileStoreOwner> update(Authentication authentication, String key, MobileStoreWrite request) {
        return Mono.defer(() -> {
            validateRequest(key, request);
            final String fingerprint;
            try {
                fingerprint = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(mapper.writeValueAsBytes(request)));
            } catch (Exception failure) {
                return Mono.error(failure(HttpStatus.BAD_REQUEST));
            }
            return identities.authenticate(authentication).flatMap(user -> {
                requireActiveSeller(user.role(), user.status());
                String principalRole = ((CanonicalPrincipal) authentication.getPrincipal()).getRole();
                return stores.update(user.publicId(), principalRole, key, fingerprint, request,
                        current -> apply(current, request));
            }).timeout(properties.timeout());
        }).onErrorMap(MobileStoreService::safeFailure);
    }

    static MobileStoreRecord apply(MobileStoreRecord current, MobileStoreWrite request) {
        if (Boolean.TRUE.equals(request.clearThumbnail()) && request.storeThumbnailFilePublicId() != null) {
            throw failure(HttpStatus.BAD_REQUEST);
        }
        String name = request.storeName() == null ? current.storeName() : requiredText(request.storeName(), 200);
        String address = request.storeAddress() == null ? current.storeAddress() : requiredText(request.storeAddress(), 500);
        BigDecimal latitude = current.storeLatitude();
        BigDecimal longitude = current.storeLongitude();
        if (Boolean.TRUE.equals(request.clearCoordinates())) {
            if (request.storeLatitude() != null || request.storeLongitude() != null) throw failure(HttpStatus.BAD_REQUEST);
            latitude = null;
            longitude = null;
        } else if (request.storeLatitude() != null || request.storeLongitude() != null) {
            if (request.storeLatitude() == null || request.storeLongitude() == null) throw failure(HttpStatus.BAD_REQUEST);
            latitude = coordinate(request.storeLatitude(), new BigDecimal("-90"), new BigDecimal("90"));
            longitude = coordinate(request.storeLongitude(), new BigDecimal("-180"), new BigDecimal("180"));
        }
        String placeReference = request.storePlaceReference() == null ? current.storePlaceReference()
                : optionalText(request.storePlaceReference(), 255);
        java.util.UUID thumbnail = Boolean.TRUE.equals(request.clearThumbnail()) ? null
                : request.storeThumbnailFilePublicId() == null ? current.storeThumbnailFilePublicId()
                : request.storeThumbnailFilePublicId();
        boolean available = request.isStoreAvailable() == null ? current.available() : request.isStoreAvailable();
        if (current.storeCompleted() && (name == null || address == null)) throw failure(HttpStatus.BAD_REQUEST);
        boolean completed = current.storeCompleted()
                || current.profileCompleted() && "SELLER".equals(current.role()) && name != null && address != null;
        return new MobileStoreRecord(current.sellerPublicId(), current.role(), current.status(), current.profileCompleted(),
                current.onboardingCompleted(), completed, name, address, latitude, longitude, placeReference,
                thumbnail, available, current.version());
    }

    private static void validateRequest(String key, MobileStoreWrite request) {
        if (key == null || key.isBlank() || key.length() > 255 || request == null
                || request.expectedVersion() == null || request.expectedVersion() < 0
                || request.expectedVersion() > 9007199254740991L
                || Boolean.TRUE.equals(request.clearThumbnail()) && request.storeThumbnailFilePublicId() != null
                || Boolean.TRUE.equals(request.clearCoordinates())
                    && (request.storeLatitude() != null || request.storeLongitude() != null)) {
            throw failure(HttpStatus.BAD_REQUEST);
        }
        if (request.storeName() != null) requiredText(request.storeName(), 200);
        if (request.storeAddress() != null) requiredText(request.storeAddress(), 500);
        if (request.storePlaceReference() != null) optionalText(request.storePlaceReference(), 255);
        if ((request.storeLatitude() == null) != (request.storeLongitude() == null)) throw failure(HttpStatus.BAD_REQUEST);
        if (request.storeLatitude() != null) {
            coordinate(request.storeLatitude(), new BigDecimal("-90"), new BigDecimal("90"));
            coordinate(request.storeLongitude(), new BigDecimal("-180"), new BigDecimal("180"));
        }
    }

    private static String requiredText(String value, int max) {
        if (value.chars().anyMatch(Character::isISOControl)) throw failure(HttpStatus.BAD_REQUEST);
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.length() > max) {
            throw failure(HttpStatus.BAD_REQUEST);
        }
        return trimmed;
    }

    private static String optionalText(String value, int max) {
        if (value.chars().anyMatch(Character::isISOControl)) throw failure(HttpStatus.BAD_REQUEST);
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        if (trimmed.length() > max) throw failure(HttpStatus.BAD_REQUEST);
        return trimmed;
    }

    private static BigDecimal coordinate(BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value.scale() > 6 || value.compareTo(min) < 0 || value.compareTo(max) > 0) throw failure(HttpStatus.BAD_REQUEST);
        return value.stripTrailingZeros();
    }

    private static void requireActiveSeller(String role, String status) {
        if (!"ACTIVE".equals(status)) throw failure(HttpStatus.FORBIDDEN);
        if (!"SELLER".equals(role)) throw failure(HttpStatus.FORBIDDEN);
    }

    private static MobileStoreOwner toOwner(MobileStoreRecord store) {
        return new MobileStoreOwner(store.sellerPublicId(), store.storeName(), store.storeAddress(),
                store.storeLatitude(), store.storeLongitude(), store.storePlaceReference(),
                store.storeThumbnailFilePublicId(), store.available(), store.storeCompleted(), store.version());
    }

    private static Throwable safeFailure(Throwable error) {
        return error instanceof ResponseStatusException ? error : ClerkIdentityVerifier.unavailable();
    }

    private static ResponseStatusException failure(HttpStatus status) {
        return new ResponseStatusException(status, "Store request could not be completed");
    }
}
