package auto.parto.dto.mobile;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record MobileStorePublic(UUID sellerPublicId, String storeName, String storeAddress,
                                BigDecimal storeLatitude, BigDecimal storeLongitude,
                                String storePlaceReference, UUID storeThumbnailFilePublicId,
                                boolean isStoreAvailable, RatingAggregate ratingAggregate,
                                SellerOfferSummary sellerOfferSummary) {
    public static MobileStorePublic from(MobileStoreOwner store) {
        return new MobileStorePublic(store.sellerPublicId(), store.storeName(), store.storeAddress(),
                store.storeLatitude(), store.storeLongitude(), store.storePlaceReference(),
                store.storeThumbnailFilePublicId(), store.isStoreAvailable(), null, null);
    }

    public record RatingAggregate(BigDecimal average, long count) {}
    public record SellerOfferSummary(long activeCount) {}
}
