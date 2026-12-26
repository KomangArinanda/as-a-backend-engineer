package lab.idp.checkout;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Tiga cara menerbitkan OrderCreated. Hanya "outbox" yang benar. Dua lainnya ada untuk dipatahkan. */
@Service
class OrderService {
    private final JdbcClient jdbc;
    private final KafkaTemplate<String, EventEnvelope> kafka;
    private final TransactionTemplate tx;
    private final Outbox outbox;

    OrderService(JdbcClient jdbc, KafkaTemplate<String, EventEnvelope> kafka, TransactionTemplate tx, Outbox outbox) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.tx = tx;
        this.outbox = outbox;
    }

    /** gagal = lempar exception sebelum commit. crash = matikan JVM tanpa ampun tepat sesudah commit. */
    void pesan(String mode, String topik, String id, String pelanggan, long total, boolean gagal, boolean crash) {
        Map<String, Object> isi = Map.of("orderId", id, "customerId", pelanggan, "totalAmount", total);
        switch (mode) {
            case "langsung" -> { // kirim DI DALAM transaksi
                tx.executeWithoutResult(s -> {
                    simpan(id, pelanggan, total);
                    kirim(topik, id, isi);
                    if (gagal) throw new IllegalStateException("commit dibatalkan");
                });
                matiBilaCrash(crash);
            }
            case "setelah" -> { // kirim SESUDAH commit
                tx.executeWithoutResult(s -> {
                    simpan(id, pelanggan, total);
                    if (gagal) throw new IllegalStateException("commit dibatalkan");
                });
                matiBilaCrash(crash);
                kirim(topik, id, isi);
            }
            case "outbox" -> { // tulis outbox dalam transaksi yang sama, poller yang mengirim
                tx.executeWithoutResult(s -> {
                    simpan(id, pelanggan, total);
                    // TODO(lab): tulis event OrderCreated ke outbox lewat outbox.tulis(topik, id, "OrderCreated", isi)
                    if (gagal) throw new IllegalStateException("commit dibatalkan");
                });
                matiBilaCrash(crash);
            }
            default -> throw new IllegalArgumentException("mode: langsung, setelah, atau outbox");
        }
    }

    private void simpan(String id, String pelanggan, long total) {
        jdbc.sql("INSERT INTO orders (order_id, customer_id, total_amount, status) VALUES (:i, :c, :t, 'PENDING')")
                .param("i", id).param("c", pelanggan).param("t", total).update();
    }

    private void kirim(String topik, String id, Map<String, Object> isi) {
        kafka.send(topik, id, new EventEnvelope(UUID.randomUUID().toString(), "OrderCreated", 1, Instant.now(), isi)).join();
    }

    private void matiBilaCrash(boolean crash) {
        if (crash) Runtime.getRuntime().halt(137); // alat uji: JVM mati di antara commit dan langkah berikutnya
    }
}
