package lab.idp.order.repository;

import java.math.BigDecimal;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RingkasanRepository {

    public record Angka(long jumlahOrder, BigDecimal totalBelanja) {}

    private final JdbcClient jdbc;

    RingkasanRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Angka angka(Long customerId) {
        return jdbc.sql("SELECT count(*), coalesce(sum(total_amount), 0) FROM orders WHERE customer_id = ?")
                .param(customerId)
                .query((rs, i) -> new Angka(rs.getLong(1), rs.getBigDecimal(2)))
                .single();
    }
}
