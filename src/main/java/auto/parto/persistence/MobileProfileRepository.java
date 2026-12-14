package auto.parto.persistence;

import auto.parto.dto.mobile.MobileBootstrap;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import java.util.UUID;
import java.time.Instant;
import java.util.function.UnaryOperator;

public final class MobileProfileRepository {
    private final DatabaseClient database;
    private final TransactionalOperator transactions;
    private final ObjectMapper mapper;
    public MobileProfileRepository(DatabaseClient database, TransactionalOperator transactions, ObjectMapper mapper) {
        this.database = database; this.transactions = transactions; this.mapper = mapper;
    }

    public Mono<MobileBootstrap> mutate(UUID owner, String principalRole, String operation, String key,
                                        String fingerprint, long version, UnaryOperator<MobileIdentityRecord> change) {
        return database.sql(MobileIdentityRepository.SELECT + " WHERE u.public_id = :id AND u.provider = 'clerk-mobile' FOR NO KEY UPDATE OF u")
                .bind("id", owner).map((row, metadata) -> MobileIdentityRepository.map(row)).one()
                .switchIfEmpty(Mono.error(failure(HttpStatus.UNAUTHORIZED)))
                .flatMap(user -> {
                    if (!"ACTIVE".equals(user.status())) return Mono.error(failure(HttpStatus.FORBIDDEN));
                    if (!("ROLE_" + user.role()).equals(principalRole)) return Mono.error(failure(HttpStatus.UNAUTHORIZED));
                    return reserve(owner, operation, key).flatMap(inserted -> {
                        if (!inserted) return replay(owner, operation, key, fingerprint);
                        if (user.version() != version || version >= 9007199254740991L) return Mono.error(failure(HttpStatus.CONFLICT));
                        MobileIdentityRecord desired = change.apply(user);
                        return requireAvatar(owner, desired.avatarPublicId()).then(update(owner, version, desired))
                                .flatMap(result -> complete(owner, operation, key, fingerprint, result));
                    });
                }).as(transactions::transactional);
    }

    public Mono<Long> purgeExpiredSnapshots(Instant now, int limit) {
        if (now == null || limit < 1 || limit > 5000) {
            return Mono.error(new IllegalArgumentException("Invalid profile snapshot cleanup bounds"));
        }
        return database.sql("""
                WITH expired AS (
                    SELECT id FROM idempotency_records
                    WHERE operation IN ('MOBILE_PROFILE_UPDATE', 'MOBILE_LANGUAGE_UPDATE')
                      AND expires_at <= :now
                    ORDER BY expires_at, id
                    FOR UPDATE SKIP LOCKED
                    LIMIT :limit
                )
                DELETE FROM idempotency_records record USING expired
                WHERE record.id = expired.id
                """).bind("now", now).bind("limit", limit).fetch().rowsUpdated().map(rows -> rows);
    }

    private Mono<Boolean> reserve(UUID owner, String operation, String key) {
        return database.sql("""
                DELETE FROM idempotency_records WHERE owner_user_id = (SELECT id FROM app_users WHERE public_id = :id)
                  AND operation = :operation AND idempotency_key = :key AND expires_at <= CURRENT_TIMESTAMP
                """).bind("id", owner).bind("operation", operation).bind("key", key).fetch().rowsUpdated()
                .then(database.sql("""
                INSERT INTO idempotency_records(owner_user_id, operation, idempotency_key, request_fingerprint, expires_at)
                SELECT id, :operation, :key, 'pending', CURRENT_TIMESTAMP + INTERVAL '7 days' FROM app_users WHERE public_id = :id
                ON CONFLICT (owner_user_id, operation, idempotency_key) DO NOTHING
                """).bind("id", owner).bind("operation", operation).bind("key", key).fetch().rowsUpdated()).map(rows -> rows == 1);
    }

    private Mono<MobileBootstrap> replay(UUID owner, String operation, String key, String fingerprint) {
        return database.sql("""
                SELECT request_fingerprint, response_status, response_body::text AS body FROM idempotency_records
                WHERE owner_user_id = (SELECT id FROM app_users WHERE public_id = :id)
                  AND operation = :operation AND idempotency_key = :key
                """).bind("id", owner).bind("operation", operation).bind("key", key)
                .map((row, metadata) -> {
                    if (!fingerprint.equals(row.get("request_fingerprint", String.class))
                            || !Integer.valueOf(200).equals(row.get("response_status", Integer.class))) throw failure(HttpStatus.CONFLICT);
                    try { return mapper.readValue(row.get("body", String.class), MobileBootstrap.class); }
                    catch (Exception invalid) { throw failure(HttpStatus.CONFLICT); }
                }).one().switchIfEmpty(Mono.error(failure(HttpStatus.CONFLICT)));
    }

    private Mono<Void> requireAvatar(UUID owner, UUID file) {
        if (file == null) return Mono.empty();
        return database.sql("""
                SELECT f.public_id FROM files f JOIN app_users u ON u.id = f.owner_user_id
                WHERE f.public_id = :file AND u.public_id = :id AND f.avatar_owner_user_id = u.id
                  AND f.status = 'ACTIVE' AND f.content_type IN ('image/jpeg','image/png','image/webp')
                FOR SHARE OF f
                """).bind("file", file).bind("id", owner).map((row, metadata) -> true).one()
                .switchIfEmpty(Mono.error(failure(HttpStatus.BAD_REQUEST))).then();
    }

    private Mono<MobileBootstrap> update(UUID owner, long version, MobileIdentityRecord value) {
        var sql = database.sql("""
                WITH audit AS (
                    INSERT INTO audit_records(public_id, actor_user_id, action, entity_type, entity_id)
                    SELECT gen_random_uuid(), id, 'UPDATE', 'app_users', id FROM app_users WHERE public_id = :id
                    RETURNING id
                )
                UPDATE app_users SET mobile_display_name = :name, mobile_phone_number = :phone,
                    mobile_preferred_language = :language, mobile_onboarding_role = :choice,
                    role = :role, mobile_profile_completed = :profile, mobile_onboarding_completed = :completed,
                    mobile_avatar_file_id = (SELECT id FROM files WHERE public_id = :avatar),
                    mobile_version = mobile_version + 1, last_audit_record_id = (SELECT id FROM audit)
                WHERE public_id = :id AND mobile_version = :version AND status = 'ACTIVE'
                """).bind("id", owner).bind("version", version).bind("name", value.displayName())
                .bind("language", value.preferredLanguage()).bind("role", value.role())
                .bind("profile", value.profileCompleted()).bind("completed", value.onboardingCompleted());
        sql = value.phoneNumber() == null ? sql.bindNull("phone", String.class) : sql.bind("phone", value.phoneNumber());
        sql = value.onboardingRole() == null ? sql.bindNull("choice", String.class) : sql.bind("choice", value.onboardingRole());
        sql = value.avatarPublicId() == null ? sql.bindNull("avatar", UUID.class) : sql.bind("avatar", value.avatarPublicId());
        return sql.fetch().rowsUpdated().flatMap(rows -> rows == 1
                ? database.sql(MobileIdentityRepository.SELECT + " WHERE u.public_id = :id").bind("id", owner)
                    .map((row, metadata) -> MobileBootstrap.from(MobileIdentityRepository.map(row))).one()
                : Mono.error(failure(HttpStatus.CONFLICT)));
    }

    private Mono<MobileBootstrap> complete(UUID owner, String operation, String key, String fingerprint, MobileBootstrap result) {
        final String body;
        try { body = mapper.writeValueAsString(result); }
        catch (Exception invalid) { return Mono.error(new IllegalStateException("Unable to encode profile snapshot")); }
        return database.sql("""
                UPDATE idempotency_records SET request_fingerprint = :fingerprint, response_status = 200,
                    response_body = CAST(:body AS jsonb)
                WHERE owner_user_id = (SELECT id FROM app_users WHERE public_id = :id)
                  AND operation = :operation AND idempotency_key = :key
                """).bind("id", owner).bind("operation", operation).bind("key", key)
                .bind("fingerprint", fingerprint).bind("body", body).fetch().rowsUpdated()
                .flatMap(rows -> rows == 1 ? Mono.just(result) : Mono.error(failure(HttpStatus.CONFLICT)));
    }
    private static ResponseStatusException failure(HttpStatus status) { return new ResponseStatusException(status, "Profile operation could not be completed"); }
}
