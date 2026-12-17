package auto.parto.security.mobile;

import auto.parto.persistence.MobileIdentityRepository;
import auto.parto.persistence.MobileProfileRepository;
import auto.parto.persistence.MobileStoreRepository;
import auto.parto.utils.JwtTokenGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.channel.ChannelOption;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;
import java.time.Clock;
import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "auth.mobile", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(MobileAuthProperties.class)
public class MobileAuthConfiguration {
    @Bean(destroyMethod = "dispose")
    ConnectionProvider mobileIdentityConnections() {
        return ConnectionProvider.builder("mobile-identity").maxConnections(8).pendingAcquireMaxCount(16)
                .pendingAcquireTimeout(Duration.ofSeconds(1)).maxIdleTime(Duration.ofSeconds(30)).build();
    }

    @Bean
    ClerkIdentityVerifier clerkIdentityVerifier(MobileAuthProperties properties, ObjectMapper mapper,
                                                ConnectionProvider mobileIdentityConnections) {
        HttpClient http = HttpClient.create(mobileIdentityConnections).followRedirect(false)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 1000).responseTimeout(properties.timeout());
        WebClient client = WebClient.builder().clientConnector(new ReactorClientHttpConnector(http))
                .codecs(config -> config.defaultCodecs().maxInMemorySize(65536)).build();
        return new ClerkIdentityVerifier(properties, client, mapper, Clock.systemUTC());
    }

    @Bean
    MobileIdentityRepository mobileIdentityRepository(@Qualifier("databaseClient") DatabaseClient database,
                                                       TransactionalOperator transactions) {
        return new MobileIdentityRepository(database, transactions);
    }

    @Bean
    MobileProfileRepository mobileProfileRepository(@Qualifier("databaseClient") DatabaseClient database,
                                                     TransactionalOperator transactions, ObjectMapper mapper) {
        return new MobileProfileRepository(database, transactions, mapper);
    }

    @Bean
    MobileStoreRepository mobileStoreRepository(@Qualifier("databaseClient") DatabaseClient database,
                                                TransactionalOperator transactions, ObjectMapper mapper) {
        return new MobileStoreRepository(database, transactions, mapper);
    }

    @Bean
    MobileStoreService mobileStoreService(MobileIdentityService identities, MobileStoreRepository stores,
                                          MobileAuthProperties properties, ObjectMapper mapper) {
        return new MobileStoreService(identities, stores, properties, mapper);
    }

    @Bean
    MobileProfileService mobileProfileService(MobileIdentityService identities, MobileProfileRepository profiles,
                                               MobileAuthProperties properties, ObjectMapper mapper) {
        return new MobileProfileService(identities, profiles, properties, mapper);
    }

    @Bean
    MobileProfileSnapshotCleanup mobileProfileSnapshotCleanup(MobileProfileRepository profiles) {
        return new MobileProfileSnapshotCleanup(profiles, Clock.systemUTC());
    }

    @Bean
    MobileIdentityService mobileIdentityService(ClerkIdentityVerifier verifier, MobileIdentityRepository identities,
                                                JwtTokenGenerator tokens, MobileAuthProperties properties) {
        return new MobileIdentityService(verifier, identities, tokens, properties, Clock.systemUTC());
    }
}
