package lab.idp.order;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class RefundController {

    private final JdbcClient db;
    private final RestClient http;

    public RefundController(JdbcClient db, @Value("${app.gateway.url}") String url) {
        this.db = db;
        this.http = RestClient.create(url);
    }

    @PostMapping("/refund/{id}")
    @Transactional
    public Map<String, Object> refund(@PathVariable long id) {
        db.sql("UPDATE orders SET status = 'REFUND' WHERE id = ?").param(id).update();
        http.post().uri("/charge?orderId={id}", id).retrieve().toBodilessEntity();
        return Map.of("id", id, "status", "REFUND");
    }
}
