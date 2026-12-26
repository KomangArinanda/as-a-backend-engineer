package lab.idp.checkout;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tiga langkah saga koreografi: pembayaran, stok, dan order. Tiap method satu transaksi lokal:
 * cek event ganda (processed_event, versi minimal dari 7-05), ubah data, tulis event berikutnya ke outbox.
 */
@Service
class SagaService {
    private final JdbcClient jdbc;
    private final Outbox outbox;

    private final boolean dedup;

    SagaService(JdbcClient jdbc, Outbox outbox, @Value("${lab.dedup:true}") boolean dedup) {
        this.jdbc = jdbc;
        this.outbox = outbox;
        this.dedup = dedup; // alat uji: false mematikan pemeriksaan processed_event
    }

    /** true kalau event ini belum pernah diproses oleh group itu. Satu transaksi dengan efek bisnis. */
    private boolean baru(EventEnvelope e, String group) {
        if (!dedup) return true;
        return jdbc.sql("INSERT INTO processed_event (event_id, consumer_group) VALUES (:e, :g) ON CONFLICT DO NOTHING")
                .param("e", e.eventId()).param("g", group).update() == 1;
    }

    /** Layanan pembayaran: OrderCreated -> PaymentCompleted atau PaymentFailed. InventoryFailed -> refund (kompensasi). */
    @Transactional
    public void bayar(EventEnvelope e) {
        if (!baru(e, "g-pay")) return;
        String id = (String) e.payload().get("orderId");
        switch (e.type()) {
            case "OrderCreated" -> {
                boolean ok = !"c-gagal".equals(e.payload().get("customerId")); // pelanggan c-gagal selalu ditolak bank
                jdbc.sql("INSERT INTO pembayaran (order_id, status) VALUES (:i, :s)")
                        .param("i", id).param("s", ok ? "PAID" : "DITOLAK").update();
                outbox.tulis("lab-saga-payment", id, ok ? "PaymentCompleted" : "PaymentFailed",
                        Map.of("orderId", id, "customerId", e.payload().get("customerId")));
            }
            case "InventoryFailed" -> {
                jdbc.sql("UPDATE pembayaran SET status = 'REFUND' WHERE order_id = :i").param("i", id).update();
                outbox.tulis("lab-saga-payment", id, "PaymentRefunded", Map.of("orderId", id));
            }
            default -> { }
        }
    }

    /** Layanan inventory: PaymentCompleted -> InventoryReserved, atau InventoryFailed kalau stok habis (pelanggan c-habis). */
    @Transactional
    public void reservasi(EventEnvelope e) {
        if (!baru(e, "g-inv") || !e.type().equals("PaymentCompleted")) return;
        String id = (String) e.payload().get("orderId");
        if ("c-habis".equals(e.payload().get("customerId"))) {
            outbox.tulis("lab-saga-inventory", id, "InventoryFailed", Map.of("orderId", id));
            return;
        }
        jdbc.sql("INSERT INTO reservasi (order_id) VALUES (:i)").param("i", id).update();
        outbox.tulis("lab-saga-inventory", id, "InventoryReserved", Map.of("orderId", id));
    }

    /** Langkah 3 (layanan order): menutup saga. InventoryReserved -> CONFIRMED, PaymentFailed -> CANCELLED. */
    @Transactional
    public void perbaruiOrder(EventEnvelope e) {
        if (!baru(e, "g-ord")) return;
        String id = (String) e.payload().get("orderId");
        switch (e.type()) {
            case "InventoryReserved" -> ubahStatus(id, "CONFIRMED");
            case "PaymentFailed", "PaymentRefunded" -> ubahStatus(id, "CANCELLED"); // kompensasi
            default -> { }
        }
    }

    private void ubahStatus(String id, String status) {
        jdbc.sql("UPDATE orders SET status = :s WHERE order_id = :i").param("s", status).param("i", id).update();
    }
}
