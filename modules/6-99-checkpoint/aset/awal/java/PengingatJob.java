package lab.idp.order;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Mengirim satu pengingat untuk tiap order yang ditandai perlu_pengingat. */
@Component
public class PengingatJob {

    private final JdbcClient db;

    public PengingatJob(JdbcClient db) {
        this.db = db;
    }

    @Scheduled(fixedDelayString = "${app.pengingat.jeda-ms}")
    public void kirim() throws InterruptedException {
        List<Long> ids = db.sql("SELECT id FROM orders WHERE perlu_pengingat AND NOT diingatkan ORDER BY id")
                .query(Long.class)
                .list();
        for (long id : ids) {
            Thread.sleep(300); // meniru pengiriman pesan
            db.sql("INSERT INTO pengingat (order_id) VALUES (?)").param(id).update();
            db.sql("UPDATE orders SET diingatkan = true WHERE id = ?").param(id).update();
        }
    }
}
