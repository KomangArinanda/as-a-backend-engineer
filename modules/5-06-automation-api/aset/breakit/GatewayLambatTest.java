package lab.idp.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class GatewayLambatTest extends ApiTestBase {

    @Test
    void gatewayLebihLambatDariTimeout_dijawab502() {
        long pelanggan = buatPelanggan();
        BigDecimal harga = hargaUnik();
        String stub = stubGateway(harga,
                "{\"status\":200,\"fixedDelayMilliseconds\":1200,\"headers\":{\"Content-Type\":\"application/json\"},"
                        + "\"jsonBody\":{\"status\":\"APPROVED\",\"ref\":\"PAY-LAMBAT\"}}");
        try {
            long id = post("/orders", bodyOrder(pelanggan, harga)).body().path("id").asLong();

            Respons r = post("/orders/" + id + "/bayar", null);

            assertThat(r.status()).isEqualTo(502);
            assertThat(get("/orders/" + id).body().path("status").asString()).isEqualTo("BARU");
        } finally {
            hapusStub(stub);
        }
    }
}
