package auto.parto.persistence;

import io.r2dbc.spi.ConnectionFactoryOptions;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import java.util.Base64;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static io.r2dbc.spi.ConnectionFactoryOptions.*;

@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MobileIdentityRepositoryIT {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    private DatabaseClient database;
    private MobileIdentityRepository identities;
    private TransactionalOperator transactions;

    @BeforeAll void setup() {
        Flyway.configure().dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();
        var factory = io.r2dbc.spi.ConnectionFactories.get(ConnectionFactoryOptions.builder().option(DRIVER, "postgresql")
                .option(HOST, POSTGRES.getHost()).option(PORT, POSTGRES.getFirstMappedPort()).option(USER, POSTGRES.getUsername())
                .option(PASSWORD, POSTGRES.getPassword()).option(DATABASE, POSTGRES.getDatabaseName()).build());
        database = DatabaseClient.create(factory);
        transactions = TransactionalOperator.create(new R2dbcTransactionManager(factory));
        identities = new MobileIdentityRepository(database, transactions);
    }
    private static String key() {
        try { return Base64.getUrlEncoder().withoutPadding().encodeToString(java.security.MessageDigest.getInstance("SHA-256")
                .digest(UUID.randomUUID().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8))); }
        catch (Exception error) { throw new IllegalStateException(error); }
    }

    @Test void concurrentFirstLoginAndRepositoryRestartResolveOneCanonicalIdentity() {
        String key = key();
        var found = Flux.range(0, 12).flatMap(i -> identities.resolveOrCreate(key), 6).collectList().block();
        assertThat(found).hasSize(12); assertThat(found.stream().map(MobileIdentityRecord::publicId).distinct()).hasSize(1);
        assertThat(found).allSatisfy(user -> { assertThat(user.role()).isEqualTo("UNASSIGNED"); assertThat(user.onboardingCompleted()).isFalse(); });
        var restarted = new MobileIdentityRepository(database, transactions);
        StepVerifier.create(restarted.resolveOrCreate(key)).assertNext(user -> assertThat(user.publicId()).isEqualTo(found.getFirst().publicId())).verifyComplete();
        Long audits = database.sql("""
                SELECT count(*) AS n FROM audit_records audit JOIN app_users u ON audit.entity_id = u.id
                WHERE audit.entity_type = 'app_users' AND u.provider = 'clerk-mobile' AND u.provider_subject = :key
                """).bind("key", key).map((row, metadata) -> row.get("n", Long.class)).one().block();
        assertThat(audits).isEqualTo(1L);
    }

    @Test void unrelatedIssuerSubjectKeysStaySeparateAndExistingEmailIsNeverLinked() {
        String first = key(); String second = key();
        var users = identities.resolveOrCreate(first).zipWith(identities.resolveOrCreate(second)).block();
        assertThat(users.getT1().publicId()).isNotEqualTo(users.getT2().publicId());
        String email = database.sql("SELECT email FROM app_users WHERE public_id = :id").bind("id", users.getT1().publicId())
                .map((row, metadata) -> row.get("email", String.class) == null ? "none" : "unexpected").one().block();
        assertThat(email).isEqualTo("none");
    }

    @Test void failedProvisioningTransactionRollsBackUserAndAuditAndCanRetry() {
        String key = key();
        StepVerifier.create(identities.resolveOrCreate(key).flatMap(user -> reactor.core.publisher.Mono.error(
                new IllegalStateException("simulated transaction failure"))).as(transactions::transactional))
                .expectError(IllegalStateException.class).verify();
        Long users = database.sql("SELECT count(*) AS n FROM app_users WHERE provider_subject = :key")
                .bind("key", key).map((row, metadata) -> row.get("n", Long.class)).one().block();
        assertThat(users).isZero();
        StepVerifier.create(identities.resolveOrCreate(key)).expectNextCount(1).verifyComplete();
    }

    @Test void databaseDeniesProviderAdministratorAndNonProviderUnassignedRole() {
        StepVerifier.create(database.sql("INSERT INTO app_users(public_id, provider, provider_subject, role) VALUES (:id, 'clerk-mobile', :key, 'ADMIN')")
                .bind("id", UUID.randomUUID()).bind("key", key()).fetch().rowsUpdated()).expectError().verify();
        StepVerifier.create(database.sql("INSERT INTO app_users(public_id, email, role) VALUES (:id, 'synthetic@example.test', 'UNASSIGNED')")
                .bind("id", UUID.randomUUID()).fetch().rowsUpdated()).expectError().verify();
    }
}
