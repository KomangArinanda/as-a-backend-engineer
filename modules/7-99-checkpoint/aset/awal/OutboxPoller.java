package lab.idp.checkout;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Poller outbox (7-09): baca baris yang belum terkirim dengan SKIP LOCKED, kirim lewat PenerbitEvent, tandai terkirim,
 * semuanya satu transaksi. At-least-once: gagal menandai berarti baris terkirim lagi. Selalu aktif.
 */
@Component
class OutboxPoller {
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final PenerbitEvent penerbit;
    private final JsonMapper json;

    OutboxPoller(JdbcClient jdbc, TransactionTemplate tx, PenerbitEvent penerbit, JsonMapper json) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.penerbit = penerbit;
        this.json = json;
    }

    record Baris(long id, String agregat, String topik, String payload) {}

    @Scheduled(fixedDelay = 500)
    void kirimBatch() {
        tx.executeWithoutResult(s -> {
            var baris = jdbc.sql("""
                    SELECT id, aggregate_id, topic, payload FROM outbox
                    WHERE sent_at IS NULL ORDER BY id LIMIT 50 FOR UPDATE SKIP LOCKED""")
                    .query((rs, i) -> new Baris(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)))
                    .list();
            for (Baris b : baris) {
                penerbit.kirim(b.topik(), b.agregat(), json.readValue(b.payload(), EventEnvelope.class)).join();
                jdbc.sql("UPDATE outbox SET sent_at = now() WHERE id = :id").param("id", b.id()).update();
            }
        });
    }
}
