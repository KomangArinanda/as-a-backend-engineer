package lab.idp.checkout;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Alat lihat lab 7-05: ringkasan efek bisnis dan tabel dedup. Bukan kode produksi. */
@RestController
class HasilController {
    private final JdbcClient db;

    HasilController(JdbcClient db) {
        this.db = db;
    }

    @GetMapping("/hasil")
    String hasil() {
        return db.sql("""
                SELECT 'fulfillment=' || count(*) || ' order_unik=' || count(DISTINCT order_id)
                    || ' total_amount=' || coalesce(sum(amount), 0)
                    || ' dedup=' || (SELECT count(*) FROM processed_event)
                    || ' status=' || (SELECT count(*) FROM status_pesanan)
                FROM fulfillment""").query(String.class).single() + "\n";
    }
}
