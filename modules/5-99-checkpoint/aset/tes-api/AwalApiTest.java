package lab.idp.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class AwalApiTest extends ApiTestBase {

    @Test
    @Tag("smoke")
    void buatLaluBayar_dibayar() {
        long pelanggan = buatPelanggan();
        BigDecimal harga = hargaUnik();
        Respons dibuat = post("/orders", bodyOrder(pelanggan, harga));
        assertThat(dibuat.status()).isEqualTo(201);

        Respons bayar = post("/orders/" + dibuat.body().path("id").asLong() + "/bayar", null);

        assertThat(bayar.status()).isEqualTo(200);
        assertThat(bayar.body().path("status").asString()).isEqualTo("DIBAYAR");
    }
}
