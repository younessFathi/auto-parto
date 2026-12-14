package auto.parto.ci;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class GithubActionsWorkflowTest {

    private static final Path WORKFLOW = Path.of(".github/workflows/ci.yml");

    @Test
    void workflowRunsBuildUnitIntegrationAndPackageStages() throws IOException {
        String content = Files.readString(WORKFLOW);

        assertThat(content).contains("actions/checkout@v4")
                .contains("actions/setup-java@v4")
                .contains("- 'fix/**'")
                .contains("bash .github/scripts/maven-central-retry.sh -B -e clean compile")
                .contains("bash .github/scripts/maven-central-retry.sh -B -e clean test")
                .contains("bash .github/scripts/maven-central-retry.sh -B -e clean verify")
                .contains("bash .github/scripts/maven-central-retry.sh -B -e clean package -DskipTests");
    }

    @Test
    void workflowCachesTheMavenWrapperAndUsesSetupJavaDependencyRepository() throws IOException {
        String content = Files.readString(WORKFLOW);

        assertThat(content).contains("MAVEN_USER_HOME: ${{ github.workspace }}/.m2")
                .contains("path: .m2/wrapper/dists")
                .contains("key: ${{ runner.os }}-maven-wrapper-${{ hashFiles('.mvn/wrapper/maven-wrapper.properties') }}")
                .doesNotContain("MAVEN_OPTS:");
        assertThat(content.split("name: Cache Maven Wrapper distribution", -1)).hasSize(5);
    }

    @Test
    void workflowRetainsShortLivedTestReportsWithoutPackagingArtifacts() throws IOException {
        String content = Files.readString(WORKFLOW);

        assertThat(content).contains("actions/upload-artifact@v4")
                .contains("path: target/surefire-reports/")
                .contains("path: target/failsafe-reports/")
                .contains("retention-days: 1")
                .doesNotContain("path: target/*.jar");
    }

    @Test
    void applicationRepositoryWorkflowNeverSchedulesJobsOnPrivateSelfHostedRunners() throws IOException {
        String content = Files.readString(WORKFLOW);

        assertThat(content).doesNotContain("self-hosted")
                .doesNotContain("postgresql-migration-gate")
                .doesNotContain("APP_POSTGRES_MIGRATION_PASSWORD")
                .doesNotContain("APP_POSTGRES_RUNTIME_PASSWORD")
                .doesNotContain("postgresql-cutover");
    }
}
