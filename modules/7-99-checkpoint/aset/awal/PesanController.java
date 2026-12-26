package lab.idp.checkout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PesanController {
    private final OrderService orders;
    private final JdbcClient jdbc;
    private final KafkaTemplate<String, EventEnvelope> kafka;

    PesanController(OrderService orders, JdbcClient jdbc, KafkaTemplate<String, EventEnvelope> kafka) {
        this.orders = orders;
        this.jdbc = jdbc;
        this.kafka = kafka;
    }

    @PostMapping("/pesan")
    String pesan(@RequestParam String id, @RequestParam(defaultValue = "c-1") String pelanggan,
                 @RequestParam(defaultValue = "50000") long total,
                 @RequestParam(defaultValue = "false") boolean gagal, @RequestParam(defaultValue = "false") boolean crash) {
        try {
            orders.pesan(id, pelanggan, total, gagal, crash);
            return "ok id=" + id + "\n";
        } catch (RuntimeException ex) {
            return "galat " + ex.getClass().getSimpleName() + ": " + ex.getMessage() + "\n";
        }
    }

    /** Alat uji urutan: lihat OrderService.urut. */
    @PostMapping("/urut")
    String urut(@RequestParam String topik, @RequestParam(defaultValue = "3") int agregat, @RequestParam(defaultValue = "5") int per) {
        orders.urut(topik, agregat, per);
        return "ok " + (agregat * per) + " event\n";
    }

    /** Alat uji duplikat: event dengan eventId SAMA dikirim `salinan` kali, salinan ke-i ke partisi i. Bukan pola produksi. */
    @PostMapping("/kirim-ganda")
    String kirimGanda(@RequestParam String topik, @RequestParam String id, @RequestParam(defaultValue = "2") int salinan) {
        EventEnvelope e = oc(id, 40000);
        List<CompletableFuture<?>> semua = new ArrayList<>();
        for (int i = 0; i < salinan; i++) semua.add(kafka.send(topik, i, id, e));
        CompletableFuture.allOf(semua.toArray(new CompletableFuture[0])).join();
        return "order=" + id + " salinan=" + salinan + " eventId=" + e.eventId() + "\n";
    }

    /** Alat uji data racun: satu OrderCreated dengan totalAmount -1, lalu `sehat` order sehat, semuanya di partisi 0. */
    @PostMapping("/kirim-racun")
    String kirimRacun(@RequestParam String topik, @RequestParam(defaultValue = "3") int sehat) {
        List<CompletableFuture<?>> semua = new ArrayList<>();
        semua.add(kafka.send(topik, 0, "racun-1", oc("racun-1", -1)));
        for (int n = 1; n <= sehat; n++) semua.add(kafka.send(topik, 0, "sehat-" + n, oc("sehat-" + n, 25000)));
        CompletableFuture.allOf(semua.toArray(new CompletableFuture[0])).join();
        return "racun=1 sehat=" + sehat + " partisi=0\n";
    }

    private static EventEnvelope oc(String id, long total) {
        return new EventEnvelope(UUID.randomUUID().toString(), "OrderCreated", 1, Instant.now(),
                Map.of("orderId", id, "customerId", "c-1", "totalAmount", total));
    }

    /** Ringkasan hitungan tabel untuk dibaca di terminal. */
    @GetMapping("/ringkas")
    String ringkas() {
        return jdbc.sql("""
                SELECT 'orders=' || (SELECT count(*) FROM orders)
                  || ' outbox=' || (SELECT count(*) FROM outbox)
                  || ' belum_terkirim=' || (SELECT count(*) FROM outbox WHERE sent_at IS NULL)
                  || ' fulfillment=' || count(*) || ' order_unik=' || count(DISTINCT order_id)
                  || ' dedup=' || (SELECT count(*) FROM processed_event)
                FROM fulfillment""").query(String.class).single() + "\n";
    }
}
