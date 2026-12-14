package auto.parto.persistence;

import auto.parto.dto.mobile.MobileStoreOwner;
import auto.parto.dto.mobile.MobileStoreWrite;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.function.UnaryOperator;

public final class MobileStoreRepository {
    private static final String SELECT = """
            SELECT u.id AS user_id, u.public_id AS seller_public_id, u.role, u.status,
                   u.mobile_profile_completed, u.mobile_onboarding_completed, u.mobile_store_completed,
                   sp.id AS seller_profile_id, sp.store_name, sp.store_address, sp.store_latitude,
                   sp.store_longitude, sp.store_place_reference, sp.store_available,
                   sp.store_version, thumb.public_id AS thumbnail_public_id
            FROM app_users u
            LEFT JOIN seller_profiles sp ON sp.user_id = u.id
            LEFT JOIN files thumb ON thumb.id = sp.store_thumbnail_file_id
                AND thumb.store_owner_user_id = u.id AND thumb.owner_user_id = u.id
                AND thumb.status = 'ACTIVE'
                AND thumb.content_type IN ('image/jpeg', 'image/png', 'image/webp')
            """;

    private final DatabaseClient database;
    private final TransactionalOperator transactions;
    private final ObjectMapper mapper;

    public MobileStoreRepository(DatabaseClient database, TransactionalOperator transactions, ObjectMapper mapper) {
        this.database = database;
        this.transactions = transactions;
        this.mapper = mapper;
    }

    public Mono<MobileStoreRecord> findOwned(UUID owner) {
        return database.sql(SELECT + " WHERE u.public_id = :owner AND u.provider = 'clerk-mobile'")
                .bind("owner", owner).map((row, metadata) -> map(row)).one();
    }

    public Mono<MobileStoreOwner> findPublic(UUID sellerPublicId) {
        return findOwned(sellerPublicId)
                .filter(store -> "SELLER".equals(store.role()) && "ACTIVE".equals(store.status())
                        && store.profileCompleted() && store.storeCompleted() && store.storeName() != null
                        && store.storeAddress() != null)
                .map(MobileStoreRepository::toOwner)
                .switchIfEmpty(Mono.error(failure(HttpStatus.NOT_FOUND)));
    }

    public Mono<MobileStoreOwner> update(UUID owner, String principalRole, String key, String fingerprint,
                                         MobileStoreWrite request,
                                         UnaryOperator<MobileStoreRecord> change) {
        return database.sql("""
                SELECT id, role, status, provider FROM app_users
                WHERE public_id = :owner AND provider = 'clerk-mobile'
                FOR NO KEY UPDATE
                """).bind("owner", owner)
                .map((row, metadata) -> new Object[]{row.get("id", Long.class), row.get("role", String.class),
                        row.get("status", String.class)})
                .one().switchIfEmpty(Mono.error(failure(HttpStatus.UNAUTHORIZED)))
                .flatMap(actor -> {
                    long userId = (Long) actor[0];
                    String role = (String) actor[1];
                    String status = (String) actor[2];
                    if (!"ACTIVE".equals(status)) return Mono.error(failure(HttpStatus.FORBIDDEN));
                    if (!"SELLER".equals(role)) return Mono.error(failure(HttpStatus.FORBIDDEN));
                    if (!"ROLE_SELLER".equals(principalRole)) return Mono.error(failure(HttpStatus.UNAUTHORIZED));
                    return reserve(owner, key).flatMap(reserved -> reserved
                            ? applyUpdate(owner, userId, key, fingerprint, request, change)
                            : replay(owner, key, fingerprint));
                }).as(transactions::transactional);
    }

    private Mono<MobileStoreOwner> applyUpdate(UUID owner, long userId, String key, String fingerprint,
                                               MobileStoreWrite request,
                                               UnaryOperator<MobileStoreRecord> change) {
        return findOwned(owner).flatMap(current -> {
            if (current.version() != request.expectedVersion()) return Mono.error(failure(HttpStatus.CONFLICT));
            MobileStoreRecord desired = change.apply(current);
            return requireThumbnail(userId, desired.storeThumbnailFilePublicId())
                    .then(ensureSellerProfile(userId))
                    .then(updateStore(userId, current, desired))
                    .then(writeStoreAudit(userId))
                    .then(updateOnboarding(userId, desired.storeCompleted()))
                    .then(findOwned(owner).map(MobileStoreRepository::toOwner))
                    .flatMap(response -> complete(owner, key, fingerprint, response));
        });
    }

    private Mono<Void> ensureSellerProfile(long userId) {
        return database.sql("""
                INSERT INTO seller_profiles (public_id, user_id)
                VALUES (:profilePublicId, :userId)
                ON CONFLICT (user_id) DO NOTHING
                """).bind("profilePublicId", UUID.randomUUID()).bind("userId", userId).fetch().rowsUpdated().then();
    }

    private Mono<Void> updateStore(long userId, MobileStoreRecord current, MobileStoreRecord desired) {
        var sql = database.sql("""
                UPDATE seller_profiles SET store_name = :name, store_address = :address,
                    store_latitude = :latitude, store_longitude = :longitude,
                    store_place_reference = :placeReference,
                    store_thumbnail_file_id = (SELECT id FROM files WHERE public_id = :thumbnail
                        AND store_owner_user_id = :userId),
                    store_available = :available, store_version = store_version + 1,
                    updated_at = CURRENT_TIMESTAMP
                WHERE user_id = :userId AND store_version = :version
                """).bind("userId", userId).bind("version", current.version())
                .bind("available", desired.available());
        sql = desired.storeName() == null ? sql.bindNull("name", String.class) : sql.bind("name", desired.storeName());
        sql = desired.storeAddress() == null ? sql.bindNull("address", String.class) : sql.bind("address", desired.storeAddress());
        sql = desired.storeLatitude() == null ? sql.bindNull("latitude", java.math.BigDecimal.class) : sql.bind("latitude", desired.storeLatitude());
        sql = desired.storeLongitude() == null ? sql.bindNull("longitude", java.math.BigDecimal.class) : sql.bind("longitude", desired.storeLongitude());
        sql = desired.storePlaceReference() == null ? sql.bindNull("placeReference", String.class) : sql.bind("placeReference", desired.storePlaceReference());
        sql = desired.storeThumbnailFilePublicId() == null ? sql.bindNull("thumbnail", UUID.class) : sql.bind("thumbnail", desired.storeThumbnailFilePublicId());
        return sql.fetch().rowsUpdated().flatMap(rows -> rows == 1 ? Mono.empty() : Mono.error(failure(HttpStatus.CONFLICT)));
    }

    private Mono<Void> writeStoreAudit(long userId) {
        return database.sql("""
                INSERT INTO audit_records(public_id, actor_user_id, action, entity_type, entity_id)
                SELECT gen_random_uuid(), sp.user_id, 'UPDATE', 'seller_profiles', sp.id
                FROM seller_profiles sp WHERE sp.user_id = :userId
                """).bind("userId", userId).fetch().rowsUpdated().then();
    }

    private Mono<Void> updateOnboarding(long userId, boolean complete) {
        return database.sql("""
                WITH audit AS (
                    INSERT INTO audit_records (public_id, actor_user_id, action, entity_type, entity_id)
                    SELECT gen_random_uuid(), id, 'UPDATE', 'app_users', id
                    FROM app_users WHERE id = :userId RETURNING id
                )
                UPDATE app_users
                SET mobile_store_completed = :storeCompleted,
                    mobile_onboarding_completed = mobile_profile_completed AND :storeCompleted,
                    last_audit_record_id = (SELECT id FROM audit)
                WHERE id = :userId AND role = 'SELLER' AND provider = 'clerk-mobile'
                """).bind("userId", userId).bind("storeCompleted", complete).fetch().rowsUpdated()
                .flatMap(rows -> rows == 1 ? Mono.empty() : Mono.error(failure(HttpStatus.CONFLICT)));
    }

    private Mono<Void> requireThumbnail(long userId, UUID thumbnail) {
        if (thumbnail == null) return Mono.empty();
        return database.sql("""
                SELECT id FROM files WHERE public_id = :thumbnail AND owner_user_id = :userId
                  AND store_owner_user_id = :userId AND status = 'ACTIVE'
                  AND content_type IN ('image/jpeg', 'image/png', 'image/webp')
                FOR SHARE
                """).bind("thumbnail", thumbnail).bind("userId", userId)
                .map((row, metadata) -> true).one()
                .switchIfEmpty(Mono.error(failure(HttpStatus.BAD_REQUEST))).then();
    }

    private Mono<Boolean> reserve(UUID owner, String key) {
        return database.sql("""
                DELETE FROM idempotency_records WHERE owner_user_id = (SELECT id FROM app_users WHERE public_id = :owner)
                  AND operation = 'MOBILE_STORE_UPDATE' AND idempotency_key = :key AND expires_at <= CURRENT_TIMESTAMP
                """).bind("owner", owner).bind("key", key).fetch().rowsUpdated()
                .then(database.sql("""
                INSERT INTO idempotency_records(owner_user_id, operation, idempotency_key, request_fingerprint, expires_at)
                SELECT id, 'MOBILE_STORE_UPDATE', :key, 'pending', CURRENT_TIMESTAMP + INTERVAL '7 days'
                FROM app_users WHERE public_id = :owner
                ON CONFLICT (owner_user_id, operation, idempotency_key) DO NOTHING
                """).bind("owner", owner).bind("key", key).fetch().rowsUpdated()).map(rows -> rows == 1);
    }

    private Mono<MobileStoreOwner> replay(UUID owner, String key, String fingerprint) {
        return database.sql("""
                SELECT request_fingerprint, response_status, response_body::text AS body FROM idempotency_records
                WHERE owner_user_id = (SELECT id FROM app_users WHERE public_id = :owner)
                  AND operation = 'MOBILE_STORE_UPDATE' AND idempotency_key = :key
                """).bind("owner", owner).bind("key", key).map((row, metadata) -> {
            if (!fingerprint.equals(row.get("request_fingerprint", String.class))
                    || !Integer.valueOf(200).equals(row.get("response_status", Integer.class))) {
                throw failure(HttpStatus.CONFLICT);
            }
            try { return mapper.readValue(row.get("body", String.class), MobileStoreOwner.class); }
            catch (Exception invalid) { throw failure(HttpStatus.CONFLICT); }
        }).one().switchIfEmpty(Mono.error(failure(HttpStatus.CONFLICT)));
    }

    private Mono<MobileStoreOwner> complete(UUID owner, String key, String fingerprint, MobileStoreOwner response) {
        final String body;
        try { body = mapper.writeValueAsString(response); }
        catch (Exception invalid) { return Mono.error(new IllegalStateException("Unable to encode store response")); }
        return database.sql("""
                UPDATE idempotency_records SET request_fingerprint = :fingerprint, response_status = 200,
                    response_body = CAST(:body AS jsonb)
                WHERE owner_user_id = (SELECT id FROM app_users WHERE public_id = :owner)
                  AND operation = 'MOBILE_STORE_UPDATE' AND idempotency_key = :key
                """).bind("owner", owner).bind("key", key).bind("fingerprint", fingerprint).bind("body", body)
                .fetch().rowsUpdated().flatMap(rows -> rows == 1 ? Mono.just(response) : Mono.error(failure(HttpStatus.CONFLICT)));
    }

    private static MobileStoreRecord map(io.r2dbc.spi.Row row) {
        return new MobileStoreRecord(row.get("seller_public_id", UUID.class), row.get("role", String.class),
                row.get("status", String.class), Boolean.TRUE.equals(row.get("mobile_profile_completed", Boolean.class)),
                Boolean.TRUE.equals(row.get("mobile_onboarding_completed", Boolean.class)),
                Boolean.TRUE.equals(row.get("mobile_store_completed", Boolean.class)),
                row.get("store_name", String.class), row.get("store_address", String.class),
                row.get("store_latitude", java.math.BigDecimal.class), row.get("store_longitude", java.math.BigDecimal.class),
                row.get("store_place_reference", String.class), row.get("thumbnail_public_id", UUID.class),
                row.get("store_available", Boolean.class) == null || Boolean.TRUE.equals(row.get("store_available", Boolean.class)),
                row.get("store_version", Long.class) == null ? 0 : row.get("store_version", Long.class));
    }

    private static MobileStoreOwner toOwner(MobileStoreRecord store) {
        return new MobileStoreOwner(store.sellerPublicId(), store.storeName(), store.storeAddress(),
                store.storeLatitude(), store.storeLongitude(), store.storePlaceReference(),
                store.storeThumbnailFilePublicId(), store.available(), store.storeCompleted(), store.version());
    }

    private static ResponseStatusException failure(HttpStatus status) {
        return new ResponseStatusException(status, "Store request could not be completed");
    }
}
