package auto.parto.persistence;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import java.util.UUID;

public final class MobileIdentityRepository {
    private static final String COLUMNS = "public_id, provider_subject, role, status, mobile_onboarding_completed, mobile_version";
    private final DatabaseClient database;
    private final TransactionalOperator transactions;

    public MobileIdentityRepository(DatabaseClient database, TransactionalOperator transactions) {
        this.database = database; this.transactions = transactions;
    }

    public Mono<MobileIdentityRecord> resolveOrCreate(String providerKey) {
        if (providerKey == null || !providerKey.matches("[A-Za-z0-9_-]{43}")) {
            return Mono.error(new IllegalArgumentException("Invalid provider identity"));
        }
        // Serialize first-login provisioning without failed duplicate inserts or orphan creation audits.
        return database.sql("SELECT pg_advisory_xact_lock(hashtextextended(:identity, 0))")
                .bind("identity", providerKey).map((row, metadata) -> true).one()
                .then(Mono.defer(() -> database.sql("SELECT " + COLUMNS + " FROM app_users WHERE provider = 'clerk-mobile' AND provider_subject = :identity")
                        .bind("identity", providerKey).map((row, metadata) -> map(row)).one()))
                .switchIfEmpty(Mono.defer(() -> database.sql("""
                        INSERT INTO app_users (public_id, provider, provider_subject, role, status)
                        VALUES (:id, 'clerk-mobile', :identity, 'UNASSIGNED', 'ACTIVE')
                        RETURNING
                        """ + COLUMNS).bind("id", UUID.randomUUID()).bind("identity", providerKey)
                        .map((row, metadata) -> map(row)).one()))
                .as(transactions::transactional);
    }

    public Mono<MobileIdentityRecord> findByPublicId(UUID id) {
        return database.sql("SELECT " + COLUMNS + " FROM app_users WHERE public_id = :id AND provider = 'clerk-mobile'")
                .bind("id", id).map((row, metadata) -> map(row)).one();
    }

    private static MobileIdentityRecord map(io.r2dbc.spi.Row row) {
        return new MobileIdentityRecord(row.get("public_id", UUID.class), row.get("provider_subject", String.class),
                row.get("role", String.class), row.get("status", String.class),
                Boolean.TRUE.equals(row.get("mobile_onboarding_completed", Boolean.class)), row.get("mobile_version", Long.class));
    }
}
