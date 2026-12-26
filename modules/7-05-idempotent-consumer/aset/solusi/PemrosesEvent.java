package lab.idp.checkout;

import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Efek bisnis checkout untuk lab 7-05. lab.dedup memilih cara menjaga efek tetap sekali:
 * tanpa, cek-dulu, unique (benar), terpisah, alami. Dipakai bertahap di K1 sampai K6.
 */
@Service
@ConditionalOnProperty("lab.konsumen")
class PemrosesEvent {
    private static final Logger log = LoggerFactory.getLogger(PemrosesEvent.class);
    private final JdbcClient db;
    private final DedupRepo dedup;
    private final JejakLab jejak;

    @Value("${lab.group}") String group;
    @Value("${lab.dedup:unique}") String mode;
    @Value("${lab.jeda-ms:0}") long jedaMs; // jeda antara cek dan catat (hanya mode cek-dulu), memperlebar celah race

    PemrosesEvent(JdbcClient db, DedupRepo dedup, JejakLab jejak) {
        this.db = db;
        this.dedup = dedup;
        this.jejak = jejak;
    }

    @Transactional
    public void proses(EventEnvelope e) {
        UUID id = UUID.fromString(e.eventId());
        log.info("MASUK mode={} eventId={}", mode, id);
        switch (mode) {
            case "tanpa" -> efek(e);
            case "cek-dulu" -> {
                if (dedup.sudahAda(group, id)) {
                    log.info("DEDUP duplikat dilewati {}", id);
                    return;
                }
                tidur(jedaMs);
                efek(e);
                dedup.catat(group, id);
            }
            case "unique" -> {
                if (dedup.catatJikaBaru(group, id) == 0) {
                    log.info("DEDUP duplikat dilewati {}", id);
                    return;
                }
                efek(e);
            }
            case "terpisah" -> {
                if (dedup.catatTerpisah(group, id) == 0) {
                    log.info("DEDUP duplikat dilewati {}", id);
                    return;
                }
                efek(e);
            }
            case "alami" -> status(e);
            default -> throw new IllegalArgumentException("lab.dedup tidak dikenal: " + mode);
        }
    }

    /** Efek bisnis: satu baris fulfillment (relatif: setiap panggilan menambah satu baris). */
    private void efek(EventEnvelope e) {
        Map<String, Object> p = e.payload();
        db.sql("INSERT INTO fulfillment (order_id, customer_id, amount) VALUES (?, ?, ?)")
                .param(p.get("orderId")).param(p.get("customerId")).param(((Number) p.get("totalAmount")).longValue()).update();
        jejak.dalamTransaksi(e);
    }

    /** Efek idempotent secara alami: menimpa status dengan nilai yang sama (K6). */
    private void status(EventEnvelope e) {
        db.sql("INSERT INTO status_pesanan (order_id, status) VALUES (?, 'DITERIMA') "
                        + "ON CONFLICT (order_id) DO UPDATE SET status = EXCLUDED.status, diubah = now()")
                .param(e.payload().get("orderId")).update();
        jejak.dalamTransaksi(e);
    }

    private static void tidur(long ms) {
        try {
            if (ms > 0) Thread.sleep(ms);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
