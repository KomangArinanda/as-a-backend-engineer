package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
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
class AwalRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

    @Autowired CustomerRepository customers;
    @Autowired OrderRepository orders;

    @Test
    void simpanOrder_bisaDibacaLagi() {
        Customer c = customers.save(new Customer("a@mail.test", "A"));
        Order o = orders.saveAndFlush(new Order("ORD-1", c, new BigDecimal("10000.00"), Instant.parse("2026-01-05T00:00:00Z")));

        assertThat(orders.findById(o.getId())).isPresent();
        assertThat(customers.findByEmail("a@mail.test")).isPresent();
    }
}
