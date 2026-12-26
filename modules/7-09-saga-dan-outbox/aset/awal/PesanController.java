package lab.idp.checkout;

import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PesanController {
    private final OrderService orders;
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;
    private final Outbox outbox;

    PesanController(OrderService orders, JdbcClient jdbc, TransactionTemplate tx, Outbox outbox) {
        this.orders = orders;
        this.jdbc = jdbc;
        this.tx = tx;
        this.outbox = outbox;
    }

    @PostMapping("/pesan")
    String pesan(@RequestParam String id, @RequestParam(defaultValue = "c-1") String pelanggan,
                 @RequestParam(defaultValue = "50000") long total, @RequestParam(defaultValue = "outbox") String mode,
                 @RequestParam(defaultValue = "lab-saga-order") String topik,
                 @RequestParam(defaultValue = "false") boolean gagal, @RequestParam(defaultValue = "false") boolean crash) {
        try {
            orders.pesan(mode, topik, id, pelanggan, total, gagal, crash);
            return "ok id=" + id + " mode=" + mode + "\n";
        } catch (RuntimeException ex) {
            return "galat " + ex.getClass().getSimpleName() + ": " + ex.getMessage() + "\n";
        }
    }

    /** Alat uji urutan: tulis `per` event OrderUpdated untuk tiap dari `agregat` order, bergantian, dalam satu transaksi. */
    @PostMapping("/urut")
    String urut(@RequestParam String topik, @RequestParam(defaultValue = "3") int agregat, @RequestParam(defaultValue = "5") int per) {
        tx.executeWithoutResult(s -> {
            for (int n = 1; n <= per; n++)
                for (int a = 1; a <= agregat; a++)
                    outbox.tulis(topik, "o-" + a, "OrderUpdated", Map.of("orderId", "o-" + a, "seq", n));
        });
        return "ok " + (agregat * per) + " baris outbox\n";
    }

    @GetMapping("/order/{id}")
    String order(@PathVariable String id) {
        return jdbc.sql("SELECT status FROM orders WHERE order_id = :i").param("i", id).query(String.class).optional()
                .orElse("TIDAK ADA") + "\n";
    }

    /** Ringkasan hitungan tabel untuk dibaca di terminal. */
    @GetMapping("/ringkas")
    String ringkas() {
        return jdbc.sql("""
                SELECT 'orders=' || (SELECT count(*) FROM orders)
                  || ' outbox=' || (SELECT count(*) FROM outbox)
                  || ' belum_terkirim=' || (SELECT count(*) FROM outbox WHERE sent_at IS NULL)
                  || ' processed=' || (SELECT count(*) FROM processed_event)""").query(String.class).single() + "\n";
    }
}
