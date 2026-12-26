package lab.idp.toko;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Kelas dasar tes integrasi: PostgreSQL asli (container), gateway palsu WireMock, tabel dikosongkan tiap tes. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
abstract class IntegrationTestBase {

    @ServiceConnection
    static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

    static final WireMockServer WM = new WireMockServer(WireMockConfiguration.options().dynamicPort());

    static {
        PG.start();
        WM.start();
    }

    @DynamicPropertySource
    static void properti(DynamicPropertyRegistry r) {
        r.add("payment.url", WM::baseUrl);
    }

    @Autowired RestTestClient http;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void bersihkan() {
        WM.resetAll();
        jdbc.execute("TRUNCATE order_items, orders, customers RESTART IDENTITY CASCADE");
    }
}
