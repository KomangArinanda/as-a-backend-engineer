package lab.idp.checkout;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Efek bisnis consumer: satu baris fulfillment per event OrderCreated. */
@Service
class PemrosesEvent {
    private static final Logger log = LoggerFactory.getLogger(PemrosesEvent.class);
    private final JdbcClient db;
    private final DedupRepo dedup;
    @Value("${lab.mati-saat-proses:}") String matiSaat; // alat uji: JVM mati tepat sebelum commit untuk order ini

    PemrosesEvent(JdbcClient db, DedupRepo dedup) {
        this.db = db;
        this.dedup = dedup;
    }

    @Transactional
    public void proses(EventEnvelope e) {
        if (!"OrderCreated".equals(e.type())) return;
        String order = (String) e.payload().get("orderId");
        long total = ((Number) e.payload().get("totalAmount")).longValue();
        if (total <= 0) throw new DataTidakValidException("totalAmount tidak valid: " + total + " (order " + order + ")");
        if (dedup.catatJikaBaru("g-cp", UUID.fromString(e.eventId())) == 0) {
            log.info("DEDUP duplikat dilewati {}", e.eventId());
            return;
        }
        log.info("PROSES order={} eventId={}", order, e.eventId());
        db.sql("INSERT INTO fulfillment (order_id, customer_id, amount) VALUES (?, ?, ?)")
                .param(order).param(e.payload().get("customerId")).param(total).update();
        if (order.equals(matiSaat)) {
            log.warn("JVM dimatikan paksa sebelum commit (alat uji)");
            Runtime.getRuntime().halt(137);
        }
    }
}
