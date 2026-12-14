package auto.parto.dto.mobile;

import com.fasterxml.jackson.annotation.*;
import jakarta.validation.constraints.*;

@com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = MobileLanguageWrite.Decoder.class)
public final class MobileLanguageWrite {
    @JsonProperty @NotNull @Pattern(regexp = "en|fr|ar") private final String language;
    @JsonProperty @NotNull @Min(0) @Max(9007199254740991L) private final Long expectedVersion;
    @JsonCreator public MobileLanguageWrite(@JsonProperty("language") String language,
                                            @JsonProperty("expectedVersion") Long expectedVersion) {
        this.language = language; this.expectedVersion = expectedVersion;
    }
    public String language() { return language; }
    public Long expectedVersion() { return expectedVersion; }
    public static final class Decoder extends com.fasterxml.jackson.databind.JsonDeserializer<MobileLanguageWrite> {
        @Override public MobileLanguageWrite deserialize(com.fasterxml.jackson.core.JsonParser parser,
                com.fasterxml.jackson.databind.DeserializationContext context) throws java.io.IOException {
            var node = StrictMobileInput.read(parser,java.util.Set.of("language","expectedVersion"));
            return new MobileLanguageWrite(StrictMobileInput.text(parser,node,"language"),StrictMobileInput.version(parser,node));
        }
    }
}
