package auto.parto.dto.mobile;

import com.fasterxml.jackson.annotation.*;
import jakarta.validation.constraints.*;
import java.util.UUID;

@com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = MobileProfileWrite.Decoder.class)
public final class MobileProfileWrite {
    @JsonProperty @Size(max = 255) private final String displayName;
    @JsonProperty @Size(max = 40) private final String phoneNumber;
    @JsonProperty @Pattern(regexp = "BUYER|SELLER") private final String onboardingRole;
    @JsonProperty private final Boolean completeOnboarding;
    @JsonProperty @NotNull @Min(0) @Max(9007199254740991L) private final Long expectedVersion;
    @JsonProperty private final UUID avatarFilePublicId;
    @JsonProperty private final Boolean clearAvatar;

    @JsonCreator
    public MobileProfileWrite(@JsonProperty("displayName") String displayName,
                              @JsonProperty("phoneNumber") String phoneNumber,
                              @JsonProperty("onboardingRole") String onboardingRole,
                              @JsonProperty("completeOnboarding") Boolean completeOnboarding,
                              @JsonProperty("expectedVersion") Long expectedVersion,
                              @JsonProperty("avatarFilePublicId") UUID avatarFilePublicId,
                              @JsonProperty("clearAvatar") Boolean clearAvatar) {
        this.displayName = displayName; this.phoneNumber = phoneNumber; this.onboardingRole = onboardingRole;
        this.completeOnboarding = completeOnboarding; this.expectedVersion = expectedVersion;
        this.avatarFilePublicId = avatarFilePublicId; this.clearAvatar = clearAvatar;
    }
    public String displayName() { return displayName; }
    public String phoneNumber() { return phoneNumber; }
    public String onboardingRole() { return onboardingRole; }
    public Boolean completeOnboarding() { return completeOnboarding; }
    public Long expectedVersion() { return expectedVersion; }
    public UUID avatarFilePublicId() { return avatarFilePublicId; }
    public Boolean clearAvatar() { return clearAvatar; }
    public static final class Decoder extends com.fasterxml.jackson.databind.JsonDeserializer<MobileProfileWrite> {
        @Override public MobileProfileWrite deserialize(com.fasterxml.jackson.core.JsonParser parser,
                com.fasterxml.jackson.databind.DeserializationContext context) throws java.io.IOException {
            var node = StrictMobileInput.read(parser, java.util.Set.of("displayName","phoneNumber","onboardingRole",
                    "completeOnboarding","expectedVersion","avatarFilePublicId","clearAvatar"));
            return new MobileProfileWrite(StrictMobileInput.text(parser,node,"displayName"),
                    StrictMobileInput.text(parser,node,"phoneNumber"), StrictMobileInput.text(parser,node,"onboardingRole"),
                    StrictMobileInput.bool(parser,node,"completeOnboarding"), StrictMobileInput.version(parser,node),
                    StrictMobileInput.uuid(parser,node,"avatarFilePublicId"), StrictMobileInput.bool(parser,node,"clearAvatar"));
        }
    }
    @Override public String toString() { return "MobileProfileWrite[redacted]"; }
}
