package auto.parto.security.mobile;

import auto.parto.dto.mobile.MobileStoreOwner;
import auto.parto.dto.mobile.MobileStoreWrite;
import auto.parto.persistence.MobileIdentityRecord;
import auto.parto.persistence.MobileStoreRecord;
import auto.parto.persistence.MobileStoreRepository;
import auto.parto.security.CanonicalPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MobileStoreServiceTest {
    private static final UUID USER = UUID.randomUUID();

    private static MobileStoreService service(MobileStoreRepository stores, MobileIdentityRecord user) {
        MobileIdentityService identities = mock(MobileIdentityService.class);
        when(identities.authenticate(any())).thenReturn(Mono.just(user));
        return new MobileStoreService(identities, stores,
                new MobileAuthProperties(false, null, null, null, null, null,
                        java.time.Duration.ofSeconds(2), null), new ObjectMapper());
    }

    private static MobileStoreRecord record(boolean profileCompleted, boolean storeCompleted,
                                            String name, String address, long version) {
        return new MobileStoreRecord(USER, "SELLER", "ACTIVE", profileCompleted, storeCompleted,
                storeCompleted, name, address, null, null, null, null, true, version);
    }

    private static MobileStoreWrite write(String name, String address, BigDecimal lat, BigDecimal lon,
                                          Boolean clearCoordinates, UUID thumbnail, Boolean clearThumbnail,
                                          Boolean available, long version) {
        return new MobileStoreWrite(name, address, lat, lon, null, thumbnail, clearThumbnail,
                clearCoordinates, available, version);
    }

    private static ResponseStatusException status(Throwable error) {
        return (ResponseStatusException) error;
    }

    @Test
    void savesDraftUntilProfileAndRequiredStoreFieldsAreComplete() {
        var initial = record(false, false, null, null, 0);
        var draft = MobileStoreService.apply(initial,
                write(" Parts Store ", null, null, null, false, null, false, null, 0));
        assertThat(draft.storeName()).isEqualTo("Parts Store");
        assertThat(draft.storeCompleted()).isFalse();

        var completed = MobileStoreService.apply(record(true, false, "Parts Store", null, 1),
                write(null, "  Sidi Moumen  ", null, null, false, null, false, false, 1));
        assertThat(completed.storeAddress()).isEqualTo("Sidi Moumen");
        assertThat(completed.storeCompleted()).isTrue();
        assertThat(completed.available()).isFalse();
    }

    @Test
    void preservesFieldsAndAllowsExplicitOptionalClears() {
        var current = new MobileStoreRecord(USER, "SELLER", "ACTIVE", true, true, true,
                "Store", "Address", new BigDecimal("33.573000"), new BigDecimal("-7.589000"),
                "place-123", UUID.randomUUID(), true, 4);
        var result = MobileStoreService.apply(current,
                write(null, null, null, null, true, null, true, null, 4));
        assertThat(result.storeCompleted()).isTrue();
        assertThat(result.storeName()).isEqualTo("Store");
        assertThat(result.storeAddress()).isEqualTo("Address");
        assertThat(result.storeLatitude()).isNull();
        assertThat(result.storeLongitude()).isNull();
        assertThat(result.storeThumbnailFilePublicId()).isNull();
        assertThat(result.available()).isTrue();
    }

    @Test
    void rejectsBlankOrUnboundedRequiredTextAndControlCharacters() {
        var current = record(true, false, null, null, 0);
        for (String value : new String[]{" ", "\nstore", "x".repeat(201)}) {
            assertThatThrownBy(() -> MobileStoreService.apply(current,
                    write(value, null, null, null, false, null, false, null, 0)))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(error -> assertThat(status(error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        }
        assertThatThrownBy(() -> MobileStoreService.apply(current,
                write("Store", "x".repeat(501), null, null, false, null, false, null, 0)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void validatesCoordinatePairBoundsAndPrecision() {
        var current = record(true, false, "Store", "Address", 0);
        var valid = MobileStoreService.apply(current, write(null, null, new BigDecimal("90.000000"),
                new BigDecimal("-180.000000"), false, null, false, null, 0));
        assertThat(valid.storeLatitude()).isEqualByComparingTo("90");
        assertThat(valid.storeLongitude()).isEqualByComparingTo("-180");
        for (MobileStoreWrite invalid : new MobileStoreWrite[]{
                write(null, null, new BigDecimal("90.000001"), new BigDecimal("0"), false, null, false, null, 0),
                write(null, null, new BigDecimal("0"), new BigDecimal("180.000001"), false, null, false, null, 0),
                write(null, null, new BigDecimal("0.1234567"), new BigDecimal("1"), false, null, false, null, 0),
                write(null, null, new BigDecimal("1"), null, false, null, false, null, 0),
                write(null, null, new BigDecimal("1"), new BigDecimal("1"), true, null, false, null, 0)}) {
            assertThatThrownBy(() -> MobileStoreService.apply(current, invalid))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(error -> assertThat(status(error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        }
    }

    @Test
    void refusesIncompleteRegressionAndConflictingThumbnailFlags() {
        var complete = record(true, true, "Store", "Address", 2);
        assertThatThrownBy(() -> MobileStoreService.apply(complete,
                write(" ", null, null, null, false, null, false, null, 2)))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> MobileStoreService.apply(complete,
                write(null, null, null, null, false, UUID.randomUUID(), true, null, 2)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void validatesIdempotencyAndDelegatesVersionedUpdateForActiveSeller() {
        var user = new MobileIdentityRecord(USER, "provider", "SELLER", "ACTIVE", false, 3);
        var repository = mock(MobileStoreRepository.class);
        var auth = authentication();
        var response = new MobileStoreOwner(USER, "Store", "Address", null, null, null,
                null, true, true, 1);
        when(repository.update(eq(USER), eq("ROLE_SELLER"), eq("key"), anyString(), any(), any()))
                .thenReturn(Mono.just(response));
        assertThat(service(repository, user).update(auth, "key", write("Store", "Address", null,
                null, false, null, false, true, 0)).block()).isEqualTo(response);
        verify(repository).update(eq(USER), eq("ROLE_SELLER"), eq("key"), anyString(), any(), any());
        assertThatThrownBy(() -> service(repository, user).update(auth, " ",
                write(null, null, null, null, false, null, false, null, 0)).block())
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(status(error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void deniesNonSellerAndInactiveOwner() {
        var store = mock(MobileStoreRepository.class);
        var auth = authentication();
        assertThatThrownBy(() -> service(store, new MobileIdentityRecord(USER, "p", "BUYER", "ACTIVE", true, 0))
                .mine(auth).block()).isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(status(error).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service(store, new MobileIdentityRecord(USER, "p", "SELLER", "LOCKED", false, 0))
                .mine(auth).block()).isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(status(error).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    private static Authentication authentication() {
        var principal = new CanonicalPrincipal(USER.toString(), USER + "@mobile.invalid", "ROLE_SELLER");
        var authentication = new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities());
        authentication.setDetails(new MobileSessionDetails("session"));
        return authentication;
    }
}
