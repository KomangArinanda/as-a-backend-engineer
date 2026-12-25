package lab.idp.toko;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AwalIntegrationTest extends IntegrationTestBase {

    static final String BODY = "{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":2,\"harga\":25000.00}]}";

    @Test
    void checkoutSukses_orderTersimpanDanDibayar() {
        jdbc.update("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");
        WM.stubFor(post(urlEqualTo("/payments")).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"status\":\"APPROVED\",\"ref\":\"PAY-1\"}")));

        http.post().uri("/orders/checkout").contentType(MediaType.APPLICATION_JSON).body(BODY)
                .exchange().expectStatus().isCreated();

        assertThat(jdbc.queryForObject("SELECT status FROM orders", String.class)).isEqualTo("DIBAYAR");
    }
}
