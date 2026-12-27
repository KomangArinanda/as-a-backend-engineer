package lab.idp.checkout;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Dasar tes dengan broker nyata dari Testcontainers (image sama dengan lab, port acak). Satu PostgreSQL dan satu broker untuk seluruh JVM tes. */
@SpringBootTest
@ActiveProfiles("test")
abstract class DasarTes extends BantuKafka {

    @ServiceConnection
    static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:" + System.getenv("KAFKA_TAG"));

    /** Bukan @ServiceConnection: KonfigurasiError membuat producer DLQ dari KafkaProperties, yang tidak disentuh @ServiceConnection. */
    @DynamicPropertySource
    static void alamatBroker(DynamicPropertyRegistry r) {
        r.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    static {
        PG.start();
        KAFKA.start();
    }
}
