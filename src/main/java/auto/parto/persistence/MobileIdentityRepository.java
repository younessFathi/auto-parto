package auto.parto.persistence;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import java.util.UUID;

public final class MobileIdentityRepository {
    static final String SELECT = """
            SELECT u.public_id, u.provider_subject, u.role, u.status, u.mobile_onboarding_completed, u.mobile_version,
                   u.mobile_display_name, u.mobile_phone_number, u.mobile_preferred_language, u.mobile_onboarding_role,
                   u.mobile_profile_completed, u.mobile_store_completed,
                   avatar.public_id AS avatar_public_id, avatar.content_type AS avatar_content_type
            FROM app_users u
            LEFT JOIN files avatar ON avatar.id = u.mobile_avatar_file_id AND avatar.avatar_owner_user_id = u.id
                                   AND avatar.owner_user_id = u.id AND avatar.status = 'ACTIVE'
            """;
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
                .then(Mono.defer(() -> database.sql(SELECT + " WHERE u.provider = 'clerk-mobile' AND u.provider_subject = :identity")
                        .bind("identity", providerKey).map((row, metadata) -> map(row)).one()))
                .switchIfEmpty(Mono.defer(() -> database.sql("""
                        INSERT INTO app_users (public_id, provider, provider_subject, role, status)
                        VALUES (:id, 'clerk-mobile', :identity, 'UNASSIGNED', 'ACTIVE')
                        RETURNING public_id
                        """).bind("id", UUID.randomUUID()).bind("identity", providerKey)
                        .map((row, metadata) -> row.get("public_id", UUID.class)).one().flatMap(this::findByPublicId)))
                .as(transactions::transactional);
    }

    public Mono<MobileIdentityRecord> findByPublicId(UUID id) {
        return database.sql(SELECT + " WHERE u.public_id = :id AND u.provider = 'clerk-mobile'")
                .bind("id", id).map((row, metadata) -> map(row)).one();
    }

    static MobileIdentityRecord map(io.r2dbc.spi.Row row) {
        return new MobileIdentityRecord(row.get("public_id", UUID.class), row.get("provider_subject", String.class),
                row.get("role", String.class), row.get("status", String.class),
                Boolean.TRUE.equals(row.get("mobile_onboarding_completed", Boolean.class)), row.get("mobile_version", Long.class), row.get("mobile_display_name", String.class),
                row.get("mobile_phone_number", String.class), row.get("mobile_preferred_language", String.class),
                row.get("mobile_onboarding_role", String.class), Boolean.TRUE.equals(row.get("mobile_profile_completed", Boolean.class)),
                Boolean.TRUE.equals(row.get("mobile_store_completed", Boolean.class)),
                row.get("avatar_public_id", UUID.class), row.get("avatar_content_type", String.class));
    }
}
