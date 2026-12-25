package lab.idp.toko;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

@Tag("B4")
class B4IntegrationTest extends IntegrationTestBase {

    @Test
    void gatewayMenolak_orderTidakTertinggalDiDatabase() {
        jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");
        WM.stubFor(post(urlEqualTo("/payments")).willReturn(aResponse().withStatus(503)));

        http.post().uri("/orders/checkout").contentType(MediaType.APPLICATION_JSON)
                .body("{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":1,\"harga\":25000.00}]}")
                .exchange().expectStatus().isEqualTo(502);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM order_items", Integer.class)).isZero();
    }
}
