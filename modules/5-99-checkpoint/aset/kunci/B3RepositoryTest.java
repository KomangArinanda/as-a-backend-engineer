package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Tag("B3")
class B3RepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

    @Autowired CustomerRepository customers;
    @Autowired OrderRepository orders;

    @Test
    void hanyaOrderBaruYangLama_yangDikembalikan() {
        Customer c = customers.save(new Customer("a@mail.test", "A"));
        Instant sekarang = Instant.parse("2026-01-05T03:00:00Z");
        Order lamaBaru = orders.save(new Order("ORD-1", c, BigDecimal.TEN, sekarang.minusSeconds(48 * 3600)));
        Order lamaDibayar = new Order("ORD-2", c, BigDecimal.TEN, sekarang.minusSeconds(48 * 3600));
        lamaDibayar.tandaiDibayar("PAY-2");
        orders.save(lamaDibayar);
        orders.save(new Order("ORD-3", c, BigDecimal.TEN, sekarang.minusSeconds(3600)));
        orders.flush();

        List<Order> hasil = orders.cariBaruSebelum(sekarang.minusSeconds(24 * 3600));

        assertThat(hasil).extracting(Order::getOrderNo).containsExactly(lamaBaru.getOrderNo());
    }
}
