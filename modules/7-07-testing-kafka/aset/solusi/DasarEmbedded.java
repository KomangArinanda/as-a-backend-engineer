package lab.idp.checkout;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Dasar tes dengan broker dalam JVM (@EmbeddedKafka). PostgreSQL tetap dari Testcontainers. */
@SpringBootTest
@EmbeddedKafka(partitions = 1, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@ActiveProfiles("test")
abstract class DasarEmbedded extends BantuKafka {

    @ServiceConnection
    static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:" + System.getenv("PG_TAG"));

    static {
        PG.start();
    }
}
