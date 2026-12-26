package lab.idp.checkout;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Poller outbox. Aktif kalau lab.poller=true. Satu instance saja: poller ganda butuh SKIP LOCKED (K3) dan penjadwal
 * yang benar (modul 6-05). TODO(verify): rujukan ke depan 6-05 (@Scheduled, ShedLock).
 */
@Component
@ConditionalOnProperty("lab.poller")
class OutboxPoller {
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    // Producer String: payload di outbox sudah berupa JSON, jangan diserialisasi dua kali. Idempotent producer dari 7-03.
    private final KafkaTemplate<String, String> kafka;
    private final int batch;
    private final String kunci; // alat uji: agregat (benar), id, atau null
    private final String kunciBaris; // alat uji: " FOR UPDATE SKIP LOCKED" (bawaan), " FOR UPDATE", atau ""
    private final AtomicInteger sisaGagalTandai;

    OutboxPoller(JdbcClient jdbc, TransactionTemplate tx, @Value("${spring.kafka.bootstrap-servers}") String bootstrap,
                 @Value("${lab.poller-batch:10}") int batch, @Value("${lab.kunci:agregat}") String kunci,
                 @Value("${lab.gagal-tandai:0}") int gagalTandai, @Value("${lab.lock:skip}") String lock) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.kafka = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                Map.<String, Object>of("bootstrap.servers", bootstrap, "acks", "all", "enable.idempotence", true),
                new StringSerializer(), new StringSerializer()));
        this.batch = batch;
        this.kunci = kunci;
        this.kunciBaris = switch (lock) { case "tunggu" -> " FOR UPDATE"; case "tidak" -> ""; default -> " FOR UPDATE SKIP LOCKED"; };
        this.sisaGagalTandai = new AtomicInteger(gagalTandai);
    }

    record Baris(long id, String agregat, String topik, String payload) {}

    private String kunciKafka(Baris b) {
        return switch (kunci) {
            case "id" -> String.valueOf(b.id());
            case "null" -> null;
            default -> b.agregat(); // urutan per agregat: semua event satu order ke partisi yang sama
        };
    }

    @Scheduled(fixedDelayString = "${lab.poller-ms:500}")
    void kirimBatch() {
        tx.executeWithoutResult(s -> {
            var baris = jdbc.sql("""
                    SELECT id, aggregate_id, topic, payload FROM outbox
                    WHERE sent_at IS NULL ORDER BY id LIMIT :n""" + kunciBaris)
                    .param("n", batch)
                    .query((rs, i) -> new Baris(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)))
                    .list();
            for (Baris b : baris) {
                kafka.send(b.topik(), kunciKafka(b), b.payload()).join(); // tunggu ack broker
                jdbc.sql("UPDATE outbox SET sent_at = now() WHERE id = :id").param("id", b.id()).update();
            }
            if (!baris.isEmpty() && sisaGagalTandai.getAndUpdate(n -> Math.max(0, n - 1)) > 0) {
                throw new IllegalStateException("gagal menandai terkirim (disimulasikan): transaksi poller di-rollback");
            }
        });
    }
}
