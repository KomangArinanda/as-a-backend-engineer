package lab.idp.toko;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.Statement;
import javax.sql.DataSource;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

/** Tes buatan "rekan": @Transactional supaya data otomatis bersih. Tes b_ menganggap rollback tes membersihkan data tes a_. */
@Transactional
@TestMethodOrder(MethodOrderer.MethodName.class)
class TransaksiTesTest extends IntegrationTestBase {

    static final String BODY = "{\"customerId\":1,\"items\":[{\"produk\":\"Kopi\",\"jumlah\":1,\"harga\":10000.00}]}";

    @Autowired DataSource dataSource;

    @Test
    void a_checkoutMembuatOrder() throws Exception {
        // pelanggan disiapkan lewat koneksi sendiri (autocommit) supaya terlihat oleh server
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.execute("INSERT INTO customers(email, full_name) VALUES ('a@mail.test', 'A')");
        }
        WM.stubFor(post(urlEqualTo("/payments")).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json").withBody("{\"status\":\"APPROVED\",\"ref\":\"P\"}")));

        http.post().uri("/orders/checkout").contentType(MediaType.APPLICATION_JSON).body(BODY)
                .exchange().expectStatus().isCreated();
    }

    @Test
    void b_databaseHarusBersihSetelahTesSebelumnya() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orders", Integer.class)).isZero();
    }
}
