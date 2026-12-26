package lab.idp.checkout;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Checkout: simpan order, lalu beri tahu layanan lain lewat event OrderCreated. */
@Service
class OrderService {
    static final String TOPIK = "lab-cp-orders";
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final PenerbitEvent penerbit;
    private final Outbox outbox;

    OrderService(JdbcClient jdbc, TransactionTemplate tx, PenerbitEvent penerbit, Outbox outbox) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.penerbit = penerbit;
        this.outbox = outbox;
    }

    /** gagal = lempar exception sebelum commit. crash = matikan JVM tanpa ampun tepat sesudah commit (alat uji). */
    void pesan(String id, String pelanggan, long total, boolean gagal, boolean crash) {
        tx.executeWithoutResult(s -> {
            jdbc.sql("INSERT INTO orders (order_id, customer_id, total_amount, status) VALUES (:i, :c, :t, 'PENDING')")
                    .param("i", id).param("c", pelanggan).param("t", total).update();
            terbitkan(TOPIK, id, "OrderCreated", Map.of("orderId", id, "customerId", pelanggan, "totalAmount", total));
            if (gagal) throw new IllegalStateException("commit dibatalkan (disimulasikan)");
        });
        if (crash) Runtime.getRuntime().halt(137);
    }

    /** Alat uji urutan: `per` event OrderUpdated untuk tiap dari `agregat` order, bergantian, masing-masing satu transaksi. */
    void urut(String topik, int agregat, int per) {
        for (int n = 1; n <= per; n++)
            for (int a = 1; a <= agregat; a++) {
                String id = "o-" + a;
                int seq = n;
                tx.executeWithoutResult(s -> terbitkan(topik, id, "OrderUpdated", Map.of("orderId", id, "seq", seq)));
            }
    }

    private void terbitkan(String topik, String agregat, String tipe, Map<String, Object> isi) {
        EventEnvelope e = new EventEnvelope(UUID.randomUUID().toString(), tipe, 1, Instant.now(), isi);
        penerbit.kirim(topik, agregat, e).join();
    }
}
