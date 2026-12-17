package auto.parto.persistence;

import java.math.BigDecimal;
import java.util.UUID;

public record MobileStoreRecord(UUID sellerPublicId, String role, String status,
                                boolean profileCompleted, boolean onboardingCompleted,
                                boolean storeCompleted, String storeName, String storeAddress,
                                BigDecimal storeLatitude, BigDecimal storeLongitude,
                                String storePlaceReference, UUID storeThumbnailFilePublicId,
                                boolean available, long version) {
    @Override public String toString() { return "MobileStoreRecord[redacted]"; }
}
