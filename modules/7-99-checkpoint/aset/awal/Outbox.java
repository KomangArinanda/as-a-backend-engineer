package lab.idp.checkout;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Menulis satu baris ke tabel outbox. Method ini TIDAK membuka transaksi sendiri: ia ikut transaksi pemanggilnya,
 * jadi baris outbox commit atau rollback bersama data bisnis. Tidak mengirim apa pun ke Kafka.
 */
@Component
@EnableScheduling // satu tempat untuk semua @Scheduled di aplikasi ini (poller dan retensi)
class Outbox {
    private final JdbcClient jdbc;
    private final JsonMapper json;

    Outbox(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    void tulis(String topik, String agregat, String tipe, Map<String, Object> payload) {
        EventEnvelope e = new EventEnvelope(UUID.randomUUID().toString(), tipe, 1, Instant.now(), payload);
        jdbc.sql("INSERT INTO outbox (aggregate_id, topic, event_type, payload) VALUES (:a, :t, :e, :p)")
                .param("a", agregat).param("t", topik).param("e", tipe).param("p", json.writeValueAsString(e))
                .update();
    }
}
