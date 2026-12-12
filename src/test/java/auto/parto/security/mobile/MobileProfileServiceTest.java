package auto.parto.security.mobile;

import auto.parto.dto.mobile.MobileBootstrap;
import auto.parto.dto.mobile.MobileProfileWrite;
import auto.parto.persistence.MobileIdentityRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

class MobileProfileServiceTest {
    private MobileIdentityRecord initial() { return new MobileIdentityRecord(UUID.randomUUID(), "key", "UNASSIGNED", "ACTIVE", false, 0); }
    private MobileProfileWrite request(String name, String phone, String role, boolean complete) {
        return new MobileProfileWrite(name, phone, role, complete, 0L, null, false);
    }
    @Test void savesDraftWithoutGrantingRoleAndCompletesBuyerWithOptionalPhone() {
        var draft = MobileProfileService.apply(initial(), request("  Synthetic buyer  ", null, "BUYER", false));
        assertThat(draft.displayName()).isEqualTo("Synthetic buyer"); assertThat(draft.role()).isEqualTo("UNASSIGNED");
        assertThat(draft.onboardingRole()).isEqualTo("BUYER"); assertThat(draft.onboardingCompleted()).isFalse();
        var buyer = MobileProfileService.apply(draft, request(null, null, null, true));
        assertThat(buyer.role()).isEqualTo("BUYER"); assertThat(buyer.onboardingCompleted()).isTrue();
        assertThat(MobileBootstrap.from(buyer).onboarding().requiredSteps()).isEmpty();
    }
    @Test void sellerRequiresStoreStepAndCannotAlterChosenRoleOrDowngradeProfile() {
        var seller = MobileProfileService.apply(initial(), request("Synthetic seller", null, "SELLER", true));
        assertThat(seller.profileCompleted()).isTrue(); assertThat(seller.onboardingCompleted()).isFalse();
        assertThat(MobileBootstrap.from(seller).onboarding().requiredSteps()).containsExactly("STORE");
        assertThatThrownBy(() -> MobileProfileService.apply(seller, request(null, null, "BUYER", false))).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> MobileProfileService.apply(seller, request("", null, null, false))).isInstanceOf(ResponseStatusException.class);
    }
    @Test void normalizesOptionalInternationalPhoneAndPreservesOmittedFields() {
        var draft = MobileProfileService.apply(initial(), request("Synthetic", "+212 (600) 12-34-56", "BUYER", false));
        assertThat(draft.phoneNumber()).isEqualTo("+212600123456");
        var unchanged = MobileProfileService.apply(draft, request(null, null, null, false));
        assertThat(unchanged.phoneNumber()).isEqualTo(draft.phoneNumber());
        assertThat(MobileProfileService.apply(draft, request(null, "", null, false)).phoneNumber()).isNull();
        for (String phone : new String[]{"0600123456", "+0000", "letters", "+1234567890123456"}) {
            assertThatThrownBy(() -> MobileProfileService.apply(draft, request(null, phone, null, false))).isInstanceOf(ResponseStatusException.class);
        }
    }
    @Test void refusesIncompleteCompletionAdminAndConflictingAvatarInput() {
        assertThatThrownBy(() -> MobileProfileService.apply(initial(), request("", null, "BUYER", true))).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> MobileProfileService.apply(initial(), request("Synthetic", null, null, true))).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> MobileProfileService.apply(initial(), request("Synthetic", null, "ADMIN", false))).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> MobileProfileService.apply(initial(), new MobileProfileWrite(null,null,null,false,0L,UUID.randomUUID(),true)))
                .isInstanceOf(ResponseStatusException.class);
    }
    @Test void bootstrapHasNoProviderOrStorageSecretsAndPrivateRecordStringsAreRedacted() throws Exception {
        var user = MobileProfileService.apply(initial(), request("Synthetic private", "+212600123456", "BUYER", true));
        var response = MobileBootstrap.from(user);
        var json = new ObjectMapper().valueToTree(response);
        assertThat(json.has("providerKey")).isFalse(); assertThat(json.has("status")).isFalse();
        assertThat(json.has("email")).isFalse(); assertThat(json.has("objectKey")).isFalse();
        assertThat(response.toString()).doesNotContain(user.displayName(), user.phoneNumber());
    }
}
