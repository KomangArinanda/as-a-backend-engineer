package lab.idp.jadwal;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Kirim satu pengingat bayar untuk tiap order NEW yang belum kedaluwarsa. */
@Component
class PengingatJob {
    private final JdbcTemplate db;
    private final String instance;

    PengingatJob(JdbcTemplate db, @Value("${app.instance}") String instance) {
        this.db = db;
        this.instance = instance;
    }

    @Scheduled(cron = "*/5 * * * * *")
    void ingatkan() throws InterruptedException {
        List<Long> ids = db.queryForList(
                "SELECT id FROM orders WHERE status = 'NEW' AND expires_at > now() AND reminded_at IS NULL ORDER BY id",
                Long.class);
        for (Long id : ids) {
            Thread.sleep(20); // panggilan ke layanan email
            db.update("INSERT INTO notifications (order_id, kind, instance) VALUES (?, 'ingat', ?)", id, instance);
            db.update("UPDATE orders SET reminded_at = now() WHERE id = ?", id);
        }
    }
}
