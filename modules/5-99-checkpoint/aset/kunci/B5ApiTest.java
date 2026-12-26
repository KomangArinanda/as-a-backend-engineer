package lab.idp.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("B5")
class B5ApiTest extends ApiTestBase {

    @Test
    void gatewayLebihLambatDariBatas_502DanDicobaDuaKali() {
        long pelanggan = buatPelanggan();
        BigDecimal harga = hargaUnik();
        long id = post("/orders", bodyOrder(pelanggan, harga)).body().path("id").asLong();
        // 1200 ms: di atas batas 500 ms dari .env, di bawah bawaan 2000 ms di kode.
        String stub = stubGateway(harga, "{\"status\":200,\"fixedDelayMilliseconds\":1200,"
                + "\"headers\":{\"Content-Type\":\"application/json\"},\"jsonBody\":{\"status\":\"APPROVED\",\"ref\":\"PAY-LAMBAT\"}}");
        try {
            Respons bayar = post("/orders/" + id + "/bayar", null);

            assertThat(bayar.status()).isEqualTo(502);
            assertThat(get("/orders/" + id).body().path("status").asString()).isEqualTo("BARU");
            assertThat(jumlahPanggilanGateway(harga)).isEqualTo(2);
        } finally {
            hapusStub(stub);
        }
    }
}
