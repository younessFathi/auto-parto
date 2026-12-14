package auto.parto.dto.mobile;

import java.math.BigDecimal;
import java.util.UUID;

public record MobileStoreOwner(UUID sellerPublicId, String storeName, String storeAddress,
                               BigDecimal storeLatitude, BigDecimal storeLongitude,
                               String storePlaceReference, UUID storeThumbnailFilePublicId,
                               boolean isStoreAvailable, boolean storeCompleted, long version) {
    @Override public String toString() { return "MobileStoreOwner[redacted]"; }
}
