package auto.parto.persistence;

import auto.parto.dto.mobile.*;
import auto.parto.security.CanonicalPrincipal;
import auto.parto.security.mobile.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.r2dbc.spi.ConnectionFactoryOptions;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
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
import reactor.test.StepVerifier;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static io.r2dbc.spi.ConnectionFactoryOptions.*;

@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MobileProfileRepositoryIT {
    @Container static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    private DatabaseClient database;
    private MobileIdentityRepository identities;
    private MobileProfileService service;
    private TransactionalOperator transactions;
    private final ObjectMapper mapper = new ObjectMapper();
    @BeforeAll void setup() {
        Flyway.configure().dataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword())
                .locations("classpath:db/migration").load().migrate();
        var factory = io.r2dbc.spi.ConnectionFactories.get(ConnectionFactoryOptions.builder().option(DRIVER,"postgresql")
                .option(HOST,POSTGRES.getHost()).option(PORT,POSTGRES.getFirstMappedPort()).option(USER,POSTGRES.getUsername())
                .option(PASSWORD,POSTGRES.getPassword()).option(DATABASE,POSTGRES.getDatabaseName()).build());
        database = DatabaseClient.create(factory); transactions = TransactionalOperator.create(new R2dbcTransactionManager(factory));
        identities = new MobileIdentityRepository(database,transactions); service = service(new MobileIdentityRepository(database,transactions));
    }
    private MobileProfileService service(MobileIdentityRepository reads) {
        var auth = mock(MobileIdentityService.class);
        when(auth.authenticate(any())).thenAnswer(call -> {
            var principal = (CanonicalPrincipal)((Authentication)call.getArgument(0)).getPrincipal();
            return reads.findByPublicId(UUID.fromString(principal.getId()));
        });
        return new MobileProfileService(auth,new MobileProfileRepository(database,transactions,mapper),
                new MobileAuthProperties(false,null,null,null,null,null,java.time.Duration.ofSeconds(5),null),mapper);
    }
    private MobileIdentityRecord user() {
        try {
            var key = Base64.getUrlEncoder().withoutPadding().encodeToString(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(UUID.randomUUID().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            return identities.resolveOrCreate(key).block();
        } catch (Exception failure) { throw new IllegalStateException(failure); }
    }
    private Authentication auth(MobileIdentityRecord user) {
        var principal = new CanonicalPrincipal(user.publicId().toString(),user.publicId()+"@mobile.invalid","ROLE_"+user.role());
        var auth = new UsernamePasswordAuthenticationToken(principal,"",principal.getAuthorities());
        auth.setDetails(new MobileSessionDetails("sess_test"));return auth;
    }
    private MobileProfileWrite request(String name,String role,boolean complete,long version) {
        return new MobileProfileWrite(name,null,role,complete,version,null,false);
    }
    private MobileIdentityRecord read(MobileIdentityRecord user) { return identities.findByPublicId(user.publicId()).block(); }
    private void status(Mono<?> operation,int status) {
        StepVerifier.create(operation).expectErrorSatisfies(error -> assertThat(((ResponseStatusException)error).getStatusCode().value()).isEqualTo(status)).verify();
    }
    private long updates(MobileIdentityRecord user) {
        return database.sql("SELECT count(*) AS n FROM audit_records a JOIN app_users u ON u.id=a.entity_id WHERE a.entity_type='app_users' AND a.action='UPDATE' AND u.public_id=:id")
                .bind("id",user.publicId()).map((row,metadata)->row.get("n",Long.class)).one().block();
    }
    @Test void draftSurvivesRestartAndLanguageUpdateWithoutGrantingRole() {
        var user=user();var auth=auth(user);
        var draft = service.update(auth,"draft",new MobileProfileWrite(" Synthetic buyer ","+212 (600) 12-34-56","BUYER",false,0L,null,false)).block();
        assertThat(draft.version()).isEqualTo(1);assertThat(draft.role()).isEqualTo("UNASSIGNED");
        assertThat(draft.phoneNumber()).isEqualTo("+212600123456");assertThat(draft.onboarding().requiredSteps()).containsExactly("PROFILE");
        var restarted=service(new MobileIdentityRepository(database,transactions));
        var language=restarted.language(auth,"language",new MobileLanguageWrite("ar",1L)).block();
        assertThat(language.displayName()).isEqualTo("Synthetic buyer");assertThat(language.preferredLanguage()).isEqualTo("ar");
        assertThat(read(user).onboardingRole()).isEqualTo("BUYER");assertThat(updates(user)).isEqualTo(2);
    }
    @Test void buyerCompletionRequiresRefreshedRoleButReplaysWithoutSecondMutation() {
        var user=user();var payload=request("Synthetic buyer","BUYER",true,0);
        var first=service.update(auth(user),"complete",payload).block();
        assertThat(first.role()).isEqualTo("BUYER");assertThat(first.onboardingCompleted()).isTrue();
        status(service.update(auth(user),"complete",payload),401);
        var replay=service.update(auth(read(user)),"complete",payload).block();
        assertThat(replay).isEqualTo(first);assertThat(updates(user)).isEqualTo(1);
        status(service.update(auth(read(user)),"role-change",request("Synthetic","SELLER",false,1)),403);
        status(service.update(auth(read(user)),"blank",request("",null,false,1)),400);
    }
    @Test void sellerProfileStopsBeforeStoreAndCannotCompleteFromClientFlagAlone() {
        var user=user();var result=service.update(auth(user),"seller",request("Synthetic seller","SELLER",true,0)).block();
        assertThat(result.role()).isEqualTo("SELLER");assertThat(result.onboardingCompleted()).isFalse();
        assertThat(result.onboarding().requiredSteps()).containsExactly("STORE");
        var again=service.update(auth(read(user)),"again",request(null,null,true,1)).block();
        assertThat(again.onboardingCompleted()).isFalse();assertThat(again.onboarding().storeCompleted()).isFalse();
    }
    @Test void competingVersionsAndSameKeyRetriesAreAtomic() {
        var user=user();var auth=auth(user);
        var outcomes=Flux.range(0,2).flatMap(i->service.update(auth,"version-"+i,request("Name"+i,"BUYER",false,0))
                .map(value->200).onErrorResume(ResponseStatusException.class,error->Mono.just(error.getStatusCode().value())),2).collectList().block();
        assertThat(outcomes).containsExactlyInAnyOrder(200,409);assertThat(updates(user)).isEqualTo(1);
        var second=user();var payload=request("Same","BUYER",false,0);
        var responses=Flux.range(0,4).flatMap(i->service.update(auth(second),"same-key",payload),4).collectList().block();
        assertThat(responses).hasSize(4).allSatisfy(value->assertThat(value.version()).isEqualTo(1));
        assertThat(updates(second)).isEqualTo(1);
        status(service.update(auth(second),"same-key",request("Changed","BUYER",false,0)),409);
    }
    @Test void idempotencyIsOwnerScopedAndInvalidInputRollsBack() {
        var first=user();var second=user();
        var one=service.update(auth(first),"shared",request("First",null,false,0)).block();
        var two=service.update(auth(second),"shared",request("Second",null,false,0)).block();
        assertThat(one.publicId()).isNotEqualTo(two.publicId());assertThat(two.displayName()).isEqualTo("Second");
        status(service.language(auth(first),"invalid",new MobileLanguageWrite("de",1L)),400);
        assertThat(read(first).version()).isEqualTo(1);assertThat(updates(first)).isEqualTo(1);
    }
    private UUID avatar(MobileIdentityRecord owner,String state) {
        UUID id=UUID.randomUUID();
        database.sql("""
                INSERT INTO files(public_id,owner_user_id,avatar_owner_user_id,object_key,original_filename,content_type,byte_size,status)
                SELECT :file,id,id,:key,'synthetic.png','image/png',1,:state FROM app_users WHERE public_id=:owner
                """).bind("file",id).bind("key",id.toString()).bind("state",state).bind("owner",owner.publicId()).fetch().rowsUpdated().block();
        return id;
    }
    @Test void avatarMustBeOwnedActiveAndDedicatedAndCanBeCleared() {
        var user=user();var other=user();var active=avatar(user,"ACTIVE");
        for (var invalid:List.of(avatar(other,"ACTIVE"),avatar(user,"PENDING"),avatar(user,"TOMBSTONED"),UUID.randomUUID())) {
            status(service.update(auth(user),UUID.randomUUID().toString(),new MobileProfileWrite(null,null,null,false,0L,invalid,false)),400);
        }
        assertThat(read(user).version()).isZero();assertThat(updates(user)).isZero();
        var attached=service.update(auth(user),"avatar",new MobileProfileWrite(null,null,null,false,0L,active,false)).block();
        assertThat(attached.avatar().publicId()).isEqualTo(active);assertThat(attached.avatar().purpose()).isEqualTo("AVATAR");
        assertThat(mapper.valueToTree(attached).toString()).doesNotContain("objectKey","providerKey");
        var cleared=service.update(auth(user),"clear",new MobileProfileWrite(null,null,null,false,1L,null,true)).block();
        assertThat(cleared.avatar()).isNull();
    }
    @Test void failedResponsePersistenceRollsBackProfileAuditAndKeyThenRetrySucceeds() {
        var user=user();
        database.sql("""
                CREATE FUNCTION reject_profile_completion() RETURNS trigger LANGUAGE plpgsql AS $$
                BEGIN IF NEW.idempotency_key='reject-complete' AND NEW.response_status=200 THEN RAISE EXCEPTION 'simulated failure'; END IF; RETURN NEW; END; $$
                """).fetch().rowsUpdated().block();
        database.sql("CREATE TRIGGER reject_profile_completion BEFORE UPDATE ON idempotency_records FOR EACH ROW EXECUTE FUNCTION reject_profile_completion()")
                .fetch().rowsUpdated().block();
        try {
            status(service.update(auth(user),"reject-complete",request("Draft","BUYER",false,0)),503);
            assertThat(read(user).version()).isZero();assertThat(updates(user)).isZero();
        } finally {
            database.sql("DROP TRIGGER reject_profile_completion ON idempotency_records").fetch().rowsUpdated().block();
            database.sql("DROP FUNCTION reject_profile_completion()").fetch().rowsUpdated().block();
        }
        assertThat(service.update(auth(user),"reject-complete",request("Draft","BUYER",false,0)).block().version()).isEqualTo(1);
    }
    @Test void expiredReplayCannotRepeatAnOldVersionButMayBeReusedForANewWrite() {
        var user=user(); service.update(auth(user),"expired",request("First",null,false,0)).block();
        database.sql("UPDATE idempotency_records SET expires_at=CURRENT_TIMESTAMP-INTERVAL '1 second' WHERE owner_user_id=(SELECT id FROM app_users WHERE public_id=:id)")
                .bind("id",user.publicId()).fetch().rowsUpdated().block();
        status(service.update(auth(user),"expired",request("First",null,false,0)),409);
        assertThat(read(user).version()).isEqualTo(1);
        var result=service.update(auth(user),"expired",request("Second",null,false,1)).block();
        assertThat(result.version()).isEqualTo(2);assertThat(updates(user)).isEqualTo(2);
    }
    @Test void cleanupRemovesExpiredUnusedSnapshotsInBoundedBatchesAndKeepsUnexpiredReplay() {
        var user=user();
        var auth=auth(user);
        var expired=service.update(auth,"unused-expired",request("Expired snapshot",null,false,0)).block();
        var current=service.update(auth,"still-valid",request("Current snapshot",null,false,1)).block();
        database.sql("UPDATE idempotency_records SET expires_at=CURRENT_TIMESTAMP-INTERVAL '1 second' WHERE idempotency_key='unused-expired'")
                .fetch().rowsUpdated().block();

        var repository=new MobileProfileRepository(database,transactions,mapper);
        assertThat(repository.purgeExpiredSnapshots(java.time.Instant.now(),1).block()).isEqualTo(1);
        assertThat(service.update(auth(read(user)),"still-valid",request("Current snapshot",null,false,1)).block()).isEqualTo(current);
        status(service.update(auth(read(user)),"unused-expired",request("Expired snapshot",null,false,0)),409);
        assertThat(database.sql("SELECT count(*) AS n FROM idempotency_records WHERE idempotency_key='unused-expired'")
                .map((row,metadata)->row.get("n",Long.class)).one().block()).isZero();
    }

    @Test void ownedMarketplaceImageCannotBeUsedAsAvatarEvenByDirectSql() {
        var user=user();service.update(auth(user),"buyer",request("Buyer","BUYER",true,0)).block();
        UUID request=UUID.randomUUID();UUID file=UUID.randomUUID();
        database.sql("INSERT INTO part_requests(public_id,buyer_user_id,name) SELECT :request,id,'Synthetic part' FROM app_users WHERE public_id=:owner")
                .bind("request",request).bind("owner",user.publicId()).fetch().rowsUpdated().block();
        database.sql("""
                INSERT INTO files(public_id,owner_user_id,part_request_id,object_key,original_filename,content_type,byte_size,status)
                SELECT :file,u.id,r.id,:key,'synthetic.png','image/png',1,'ACTIVE' FROM app_users u JOIN part_requests r ON r.buyer_user_id=u.id
                WHERE u.public_id=:owner AND r.public_id=:request
                """).bind("file",file).bind("key",file.toString()).bind("owner",user.publicId()).bind("request",request).fetch().rowsUpdated().block();
        status(service.update(auth(read(user)),"wrong-purpose",new MobileProfileWrite(null,null,null,false,1L,file,false)),400);
        StepVerifier.create(database.sql("""
                WITH audit AS (INSERT INTO audit_records(public_id,actor_user_id,action,entity_type,entity_id)
                  SELECT gen_random_uuid(),id,'UPDATE','app_users',id FROM app_users WHERE public_id=:owner RETURNING id)
                UPDATE app_users SET mobile_avatar_file_id=(SELECT id FROM files WHERE public_id=:file),
                  last_audit_record_id=(SELECT id FROM audit) WHERE public_id=:owner
                """).bind("owner",user.publicId()).bind("file",file).fetch().rowsUpdated())
                .expectErrorSatisfies(error -> {
                    Throwable cause=error; while(cause.getCause()!=null) cause=cause.getCause();
                    assertThat(cause).isInstanceOf(io.r2dbc.spi.R2dbcException.class);
                    assertThat(((io.r2dbc.spi.R2dbcException)cause).getSqlState()).isEqualTo("23503");
                }).verify();
        assertThat(read(user).avatarPublicId()).isNull();assertThat(read(user).version()).isEqualTo(1);
    }

    @Test void suspendedAccountCannotReplayItsPreviouslySuccessfulWrite() {
        var user=user();service.update(auth(user),"saved",request("Draft",null,false,0)).block();
        database.sql("""
                WITH audit AS (INSERT INTO audit_records(public_id,actor_user_id,action,entity_type,entity_id)
                SELECT gen_random_uuid(),id,'UPDATE','app_users',id FROM app_users WHERE public_id=:id RETURNING id)
                UPDATE app_users SET status='LOCKED',last_audit_record_id=(SELECT id FROM audit) WHERE public_id=:id
                """).bind("id",user.publicId()).fetch().rowsUpdated().block();
        status(service.update(auth(user),"saved",request("Draft",null,false,0)),403);
    }
}
