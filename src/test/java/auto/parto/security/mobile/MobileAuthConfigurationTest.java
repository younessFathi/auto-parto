package auto.parto.security.mobile;

import auto.parto.persistence.MobileIdentityRepository;
import auto.parto.persistence.MobileProfileRepository;
import auto.parto.persistence.MobileStoreRepository;
import auto.parto.utils.JwtTokenGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.reactive.TransactionalOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class MobileAuthConfigurationTest {
    @Test
    void enabledMobileIdentityUsesApplicationDatabaseWhenSeparateAuditClientExists() {
        DatabaseClient application = mock(DatabaseClient.class);
        DatabaseClient audit = mock(DatabaseClient.class);
        new ApplicationContextRunner()
                .withUserConfiguration(MobileAuthConfiguration.class)
                .withBean("databaseClient", DatabaseClient.class, () -> application)
                .withBean("auditDatabaseClient", DatabaseClient.class, () -> audit)
                .withBean(TransactionalOperator.class, () -> mock(TransactionalOperator.class))
                .withBean(ObjectMapper.class, ObjectMapper::new)
                .withBean(JwtTokenGenerator.class, () -> mock(JwtTokenGenerator.class))
                .withPropertyValues("jwt.expiration=60000", "auth.mobile.enabled=true",
                        "auth.mobile.issuer=https://identity.example.test",
                        "auth.mobile.audience=auto-parto",
                        "auth.mobile.secret-key=synthetic-secret")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    var repository = context.getBean(MobileIdentityRepository.class);
                    assertThat(ReflectionTestUtils.getField(repository, "database")).isSameAs(application);
                    assertThat(context).hasSingleBean(MobileIdentityService.class);
                    assertThat(ReflectionTestUtils.getField(context.getBean(MobileProfileRepository.class), "database")).isSameAs(application);
                    assertThat(ReflectionTestUtils.getField(context.getBean(MobileStoreRepository.class), "database")).isSameAs(application);
                });
    }
}
