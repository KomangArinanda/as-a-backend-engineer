package lab.idp.order.web;

import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Fitur baru yang "buru-buru rilis": impor order dari mitra.
@RestController
public class ImporController {

    static class BarisRusakException extends Exception {
        BarisRusakException(int baris) {
            super("baris " + baris + " rusak");
        }
    }

    private final JdbcClient jdbc;

    ImporController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping("/api/impor")
    @Transactional
    public Map<String, Integer> impor(@RequestParam(defaultValue = "5") int jumlah,
            @RequestParam(defaultValue = "0") int rusak) throws BarisRusakException {
        for (int i = 1; i <= jumlah; i++) {
            if (i == rusak) {
                throw new BarisRusakException(i);
            }
            jdbc.sql("""
                    INSERT INTO orders (order_no, customer_id, status, total_amount, created_at)
                    VALUES (?, 1, 'PENDING', 0, now())""")
                    .param("IMP-" + UUID.randomUUID().toString().substring(0, 8)).update();
        }
        return Map.of("tersimpan", jumlah);
    }
}
