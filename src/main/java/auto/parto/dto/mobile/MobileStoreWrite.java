package auto.parto.dto.mobile;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

@JsonDeserialize(using = MobileStoreWrite.Decoder.class)
public final class MobileStoreWrite {
    @JsonProperty private final String storeName;
    @JsonProperty private final String storeAddress;
    @JsonProperty @DecimalMin("-90") @DecimalMax("90") private final BigDecimal storeLatitude;
    @JsonProperty @DecimalMin("-180") @DecimalMax("180") private final BigDecimal storeLongitude;
    @JsonProperty private final String storePlaceReference;
    @JsonProperty private final UUID storeThumbnailFilePublicId;
    @JsonProperty private final Boolean clearThumbnail;
    @JsonProperty private final Boolean clearCoordinates;
    @JsonProperty private final Boolean isStoreAvailable;
    @JsonProperty @NotNull @Min(0) @Max(9007199254740991L) private final Long expectedVersion;

    public MobileStoreWrite(String storeName, String storeAddress, BigDecimal storeLatitude,
                            BigDecimal storeLongitude, String storePlaceReference,
                            UUID storeThumbnailFilePublicId, Boolean clearThumbnail,
                            Boolean clearCoordinates, Boolean isStoreAvailable, Long expectedVersion) {
        this.storeName = storeName;
        this.storeAddress = storeAddress;
        this.storeLatitude = storeLatitude;
        this.storeLongitude = storeLongitude;
        this.storePlaceReference = storePlaceReference;
        this.storeThumbnailFilePublicId = storeThumbnailFilePublicId;
        this.clearThumbnail = clearThumbnail;
        this.clearCoordinates = clearCoordinates;
        this.isStoreAvailable = isStoreAvailable;
        this.expectedVersion = expectedVersion;
    }

    public String storeName() { return storeName; }
    public String storeAddress() { return storeAddress; }
    public BigDecimal storeLatitude() { return storeLatitude; }
    public BigDecimal storeLongitude() { return storeLongitude; }
    public String storePlaceReference() { return storePlaceReference; }
    public UUID storeThumbnailFilePublicId() { return storeThumbnailFilePublicId; }
    public Boolean clearThumbnail() { return clearThumbnail; }
    public Boolean clearCoordinates() { return clearCoordinates; }
    public Boolean isStoreAvailable() { return isStoreAvailable; }
    public Long expectedVersion() { return expectedVersion; }

    public static final class Decoder extends JsonDeserializer<MobileStoreWrite> {
        @Override public MobileStoreWrite deserialize(com.fasterxml.jackson.core.JsonParser parser,
                                                       com.fasterxml.jackson.databind.DeserializationContext context)
                throws java.io.IOException {
            var node = StrictMobileInput.read(parser, Set.of("storeName", "storeAddress", "storeLatitude",
                    "storeLongitude", "storePlaceReference", "storeThumbnailFilePublicId", "clearThumbnail",
                    "clearCoordinates", "isStoreAvailable", "expectedVersion"));
            return new MobileStoreWrite(StrictMobileInput.text(parser, node, "storeName"),
                    StrictMobileInput.text(parser, node, "storeAddress"), StrictMobileInput.decimal(parser, node, "storeLatitude"),
                    StrictMobileInput.decimal(parser, node, "storeLongitude"), StrictMobileInput.text(parser, node, "storePlaceReference"),
                    StrictMobileInput.uuid(parser, node, "storeThumbnailFilePublicId"), StrictMobileInput.bool(parser, node, "clearThumbnail"),
                    StrictMobileInput.bool(parser, node, "clearCoordinates"), StrictMobileInput.bool(parser, node, "isStoreAvailable"),
                    StrictMobileInput.version(parser, node));
        }
    }

    @Override public String toString() { return "MobileStoreWrite[redacted]"; }
}
