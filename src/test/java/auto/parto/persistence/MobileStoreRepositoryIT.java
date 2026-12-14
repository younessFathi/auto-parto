package auto.parto.persistence;

import auto.parto.dto.mobile.MobileStoreWrite;
import auto.parto.security.CanonicalPrincipal;
import auto.parto.security.mobile.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.r2dbc.spi.ConnectionFactoryOptions;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.UUID;

import static io.r2dbc.spi.ConnectionFactoryOptions.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MobileStoreRepositoryIT {
    @Container private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    private DatabaseClient database;
    private MobileIdentityRepository identities;
    private TransactionalOperator transactions;
    private MobileStoreService service;

    @BeforeAll void setup() {
        Flyway.configure().dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();
        var factory = io.r2dbc.spi.ConnectionFactories.get(ConnectionFactoryOptions.builder()
                .option(DRIVER, "postgresql").option(HOST, POSTGRES.getHost())
                .option(PORT, POSTGRES.getFirstMappedPort()).option(USER, POSTGRES.getUsername())
                .option(PASSWORD, POSTGRES.getPassword()).option(DATABASE, POSTGRES.getDatabaseName()).build());
        database = DatabaseClient.create(factory);
        transactions = TransactionalOperator.create(new R2dbcTransactionManager(factory));
        identities = new MobileIdentityRepository(database, transactions);
        var auth = mock(MobileIdentityService.class);
        when(auth.authenticate(any())).thenAnswer(call -> {
            Authentication authentication = call.getArgument(0);
            CanonicalPrincipal principal = (CanonicalPrincipal) authentication.getPrincipal();
            return identities.findByPublicId(UUID.fromString(principal.getId()));
        });
        var repository = new MobileStoreRepository(database, transactions, new ObjectMapper());
        service = new MobileStoreService(auth, repository,
                new MobileAuthProperties(false, null, null, null, null, null,
                        java.time.Duration.ofSeconds(5), null), new ObjectMapper());
    }

    private MobileIdentityRecord createActor(String role, boolean completed) {
        try {
            String key = Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8)));
            MobileIdentityRecord user = identities.resolveOrCreate(key).block();
            database.sql("""
                    WITH audit AS (
                        INSERT INTO audit_records (public_id, actor_user_id, action, entity_type, entity_id)
                        SELECT gen_random_uuid(), id, 'UPDATE', 'app_users', id
                        FROM app_users WHERE public_id = :id RETURNING id
                    )
                    UPDATE app_users SET role = :role, mobile_onboarding_role = :role,
                        mobile_display_name = 'Synthetic actor', mobile_profile_completed = TRUE,
                        mobile_onboarding_completed = :completed,
                        last_audit_record_id = (SELECT id FROM audit)
                    WHERE public_id = :id
                    """).bind("role", role).bind("completed", completed).bind("id", user.publicId())
                    .fetch().rowsUpdated().block();
            return identities.findByPublicId(user.publicId()).block();
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private Authentication authentication(MobileIdentityRecord user) {
        var principal = new CanonicalPrincipal(user.publicId().toString(), user.publicId() + "@mobile.invalid",
                "ROLE_" + user.role());
        var authentication = new UsernamePasswordAuthenticationToken(principal, "", principal.getAuthorities());
        authentication.setDetails(new MobileSessionDetails("synthetic-session"));
        return authentication;
    }

    private MobileStoreWrite write(String name, String address, BigDecimal latitude, BigDecimal longitude,
                                   Boolean clearCoordinates, UUID thumbnail, Boolean clearThumbnail,
                                   Boolean available, long version) {
        return new MobileStoreWrite(name, address, latitude, longitude, null, thumbnail, clearThumbnail,
                clearCoordinates, available, version);
    }

    private void expectStatus(Mono<?> publisher, int code) {
        reactor.test.StepVerifier.create(publisher)
                .expectErrorSatisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode().value()).isEqualTo(code))
                .verify();
    }

    @Test void savesDraftResumesCompletesAuditsAndReplaysIdempotently() {
        var seller = createActor("SELLER", false);
        var auth = authentication(seller);
        var draft = service.update(auth, "draft", write("  Store One ", null, null, null, false, null, false, null, 0)).block();
        assertThat(draft.storeName()).isEqualTo("Store One");
        assertThat(draft.storeCompleted()).isFalse();
        assertThat(service.mine(auth).block()).isEqualTo(draft);

        var complete = service.update(auth, "complete", write(null, "Address", new BigDecimal("33.573000"),
                new BigDecimal("-7.589000"), false, null, false, false, 1)).block();
        assertThat(complete.storeCompleted()).isTrue();
        assertThat(complete.isStoreAvailable()).isFalse();
        assertThat(complete.version()).isEqualTo(2);
        assertThat(identities.findByPublicId(seller.publicId()).block().onboardingCompleted()).isTrue();
        var replay = service.update(authentication(identities.findByPublicId(seller.publicId()).block()), "complete",
                write(null, "Address", new BigDecimal("33.573000"), new BigDecimal("-7.589000"),
                        false, null, false, false, 1)).block();
        assertThat(replay).isEqualTo(complete);
        assertThat(auditCount(seller.publicId())).isEqualTo(2);
        assertThat(userAuditCount(seller.publicId())).isEqualTo(4);
    }

    @Test void rejectsStaleWritesAndSerializesConcurrentStoreEdits() {
        var seller = createActor("SELLER", false);
        var auth = authentication(seller);
        var first = service.update(auth, "first", write("Store", null, null, null, false, null, false, null, 0));
        var second = service.update(auth, "second", write("Other", null, null, null, false, null, false, null, 0));
        var results = Flux.merge(first.materialize(), second.materialize()).collectList().block();
        assertThat(results).hasSize(2);
        assertThat(results.stream().filter(signal -> signal.isOnNext())).hasSize(1);
        assertThat(results.stream().filter(signal -> signal.isOnError()
                && signal.getThrowable() instanceof ResponseStatusException error
                && error.getStatusCode().value() == 409)).hasSize(1);
        expectStatus(service.update(authentication(identities.findByPublicId(seller.publicId()).block()), "stale",
                write("Stale", null, null, null, false, null, false, null, 0)), 409);
        assertThat(service.mine(authentication(identities.findByPublicId(seller.publicId()).block())).block().version()).isEqualTo(1);
    }

    @Test void publicVisibilityRequiresCompletedActiveStoreButPreservesUnavailableVisibility() {
        var buyer = createActor("BUYER", true);
        var buyerAuth = authentication(buyer);
        var seller = createActor("SELLER", false);
        expectStatus(service.publicStore(buyerAuth, seller.publicId()), 404);
        var sellerAuth = authentication(seller);
        service.update(sellerAuth, "visible", write("Store", "Address", null, null, false, null, false, true, 0)).block();
        assertThat(service.publicStore(buyerAuth, seller.publicId()).block().isStoreAvailable()).isTrue();
        service.update(authentication(identities.findByPublicId(seller.publicId()).block()), "unavailable",
                write(null, null, null, null, false, null, false, false, 1)).block();
        assertThat(service.publicStore(buyerAuth, seller.publicId()).block().isStoreAvailable()).isFalse();
        database.sql("""
                WITH audit AS (
                    INSERT INTO audit_records (public_id, actor_user_id, action, entity_type, entity_id)
                    SELECT gen_random_uuid(), id, 'UPDATE', 'app_users', id
                    FROM app_users WHERE public_id = :id RETURNING id
                )
                UPDATE app_users SET status='LOCKED', last_audit_record_id=(SELECT id FROM audit)
                WHERE public_id=:id
                """).bind("id", seller.publicId()).fetch().rowsUpdated().block();
        expectStatus(service.publicStore(buyerAuth, seller.publicId()), 404);
        expectStatus(service.publicStore(buyerAuth, UUID.randomUUID()), 404);
    }

    @Test void acceptsOnlyActiveOwnedImageFilesWithStorePurposeAndEnforcesTheDatabaseBoundary() {
        var seller = createActor("SELLER", false);
        var auth = authentication(seller);
        service.update(auth, "complete", write("Store", "Address", null, null, false, null, false, true, 0)).block();
        UUID active = file(seller.publicId(), "ACTIVE", "image/png");
        var attached = service.update(authentication(identities.findByPublicId(seller.publicId()).block()), "attach",
                write(null, null, null, null, false, active, false, null, 1)).block();
        assertThat(attached.storeThumbnailFilePublicId()).isEqualTo(active);
        UUID pending = file(seller.publicId(), "PENDING", "image/png");
        UUID badType = file(seller.publicId(), "ACTIVE", "application/pdf");
        var foreignSeller = createActor("SELLER", false);
        service.update(authentication(foreignSeller), "foreign-init", write("Other", "Address", null, null, false, null, false, null, 0)).block();
        UUID foreign = file(foreignSeller.publicId(), "ACTIVE", "image/png");
        var current = authentication(identities.findByPublicId(seller.publicId()).block());
        expectStatus(service.update(current, "pending", write(null, null, null, null, false, pending, false, null, 2)), 400);
        expectStatus(service.update(current, "bad-type", write(null, null, null, null, false, badType, false, null, 2)), 400);
        expectStatus(service.update(current, "foreign", write(null, null, null, null, false, foreign, false, null, 2)), 400);
        var cleared = service.update(current, "clear", write(null, null, null, null, false, null, true, null, 2)).block();
        assertThat(cleared.storeThumbnailFilePublicId()).isNull();
        assertThat(storeVersion(seller.publicId())).isEqualTo(3);
        expectSqlState(database.sql("""
                UPDATE seller_profiles SET store_thumbnail_file_id=(SELECT id FROM files WHERE public_id=:file)
                WHERE user_id=(SELECT id FROM app_users WHERE public_id=:owner)
                """).bind("file", foreign).bind("owner", seller.publicId()).fetch().rowsUpdated(), "23503");
        expectSqlState(database.sql("""
                UPDATE seller_profiles SET store_latitude=12
                WHERE user_id=(SELECT id FROM app_users WHERE public_id=:owner)
                """).bind("owner", seller.publicId()).fetch().rowsUpdated(), "23514");
    }

    @Test void rollsBackStoreAuditOnPersistenceFailureAndAllowsSameKeyRetry() {
        var seller = createActor("SELLER", false);
        var auth = authentication(seller);
        database.sql("""
                CREATE FUNCTION reject_mobile_store_update() RETURNS trigger LANGUAGE plpgsql AS $$
                BEGIN IF NEW.store_name='Trigger failure' THEN RAISE EXCEPTION 'synthetic store failure'; END IF; RETURN NEW; END; $$
                """).fetch().rowsUpdated().block();
        database.sql("CREATE TRIGGER reject_mobile_store_update BEFORE UPDATE ON seller_profiles FOR EACH ROW EXECUTE FUNCTION reject_mobile_store_update()")
                .fetch().rowsUpdated().block();
        try {
            expectStatus(service.update(auth, "retry", write("Trigger failure", "Address", null, null, false,
                    null, false, null, 0)), 503);
            assertThat(storeVersion(seller.publicId())).isNull();
            assertThat(auditCount(seller.publicId())).isZero();
            assertThat(userAuditCount(seller.publicId())).isEqualTo(2);
        } finally {
            database.sql("DROP TRIGGER reject_mobile_store_update ON seller_profiles").fetch().rowsUpdated().block();
            database.sql("DROP FUNCTION reject_mobile_store_update()").fetch().rowsUpdated().block();
        }
        assertThat(service.update(auth, "retry", write("Store", "Address", null, null, false,
                null, false, null, 0)).block().version()).isEqualTo(1);
    }

    private UUID file(UUID owner, String state, String contentType) {
        UUID publicId = UUID.randomUUID();
        database.sql("""
                INSERT INTO files (public_id, owner_user_id, store_owner_user_id, object_key,
                    original_filename, content_type, byte_size, status)
                SELECT :publicId, u.id, u.id, :objectKey, 'store.png', :contentType, 32, :status
                FROM app_users u WHERE u.public_id=:owner
                """).bind("publicId", publicId).bind("objectKey", "store/" + publicId)
                .bind("contentType", contentType).bind("status", state).bind("owner", owner)
                .fetch().rowsUpdated().block();
        return publicId;
    }

    private Long storeVersion(UUID owner) {
        return database.sql("SELECT store_version FROM seller_profiles WHERE user_id=(SELECT id FROM app_users WHERE public_id=:id)")
                .bind("id", owner).map((row, metadata) -> row.get("store_version", Long.class)).one().block();
    }

    private long auditCount(UUID owner) {
        return database.sql("SELECT count(*) AS n FROM audit_records a JOIN seller_profiles sp ON sp.id=a.entity_id WHERE a.entity_type='seller_profiles' AND sp.user_id=(SELECT id FROM app_users WHERE public_id=:id)")
                .bind("id", owner).map((row, metadata) -> row.get("n", Long.class)).one().block();
    }

    private long userAuditCount(UUID owner) {
        return database.sql("SELECT count(*) AS n FROM audit_records a JOIN app_users u ON u.id=a.entity_id WHERE a.entity_type='app_users' AND u.public_id=:id")
                .bind("id", owner).map((row, metadata) -> row.get("n", Long.class)).one().block();
    }

    private void expectSqlState(Mono<Long> publisher, String sqlState) {
        reactor.test.StepVerifier.create(publisher).expectErrorSatisfies(error -> {
            Throwable current = error;
            while (current.getCause() != null) current = current.getCause();
            assertThat(((io.r2dbc.spi.R2dbcException) current).getSqlState()).isEqualTo(sqlState);
        }).verify();
    }
}
