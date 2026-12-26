package lab.idp.order;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final JdbcClient db;
    private final PaymentGateway gateway;
    private final long jedaEmailMs;

    public OrderService(JdbcClient db, PaymentGateway gateway,
                        @Value("${app.email.jeda-ms}") long jedaEmailMs) {
        this.db = db;
        this.gateway = gateway;
        this.jedaEmailMs = jedaEmailMs;
    }

    public Map<String, Object> cari(long id) {
        return db.sql("SELECT id, pemilik, total, status FROM orders WHERE id = ?")
                .param(id)
                .query()
                .listOfRows()
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public long buat(String pemilik, OrderController.OrderBaru baru) {
        long id = db.sql("INSERT INTO orders (pemilik, total) VALUES (?, ?) RETURNING id")
                .params(pemilik, baru.total())
                .query(Long.class)
                .single();
        log.info("order baru id={} email={} kartu={}", id, baru.email(), baru.nomorKartu());
        kirimEmail(id);
        return id;
    }

    /** Server email lambat ditiru dengan jeda. */
    @Async
    public void kirimEmail(long id) {
        try {
            Thread.sleep(jedaEmailMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        log.info("email terkirim order={}", id);
    }

    @Transactional
    public String bayar(long id) {
        var order = cari(id);
        if ("LUNAS".equals(order.get("status"))) {
            return "LUNAS";
        }
        gateway.tagih(id);
        db.sql("UPDATE orders SET status = 'LUNAS' WHERE id = ?").param(id).update();
        return "LUNAS";
    }
}
