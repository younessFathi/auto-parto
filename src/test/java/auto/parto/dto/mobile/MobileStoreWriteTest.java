package auto.parto.dto.mobile;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MobileStoreWriteTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void explicitNullOptionalFieldsAreTreatedAsOmitted() throws Exception {
        MobileStoreWrite request = mapper.readValue("""
                {"storeName":null,"storeLatitude":null,"isStoreAvailable":null,"expectedVersion":0}
                """, MobileStoreWrite.class);

        assertThat(request.storeName()).isNull();
        assertThat(request.storeLatitude()).isNull();
        assertThat(request.isStoreAvailable()).isNull();
        assertThat(request.expectedVersion()).isZero();
    }

    @Test
    void expectedVersionNullIsStillMissing() throws Exception {
        MobileStoreWrite request = mapper.readValue("""
                {"storeName":null,"expectedVersion":null}
                """, MobileStoreWrite.class);

        assertThat(request.expectedVersion()).isNull();
    }
}
