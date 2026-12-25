package lab.idp.toko.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PoinRepository {

    private final JdbcClient jdbc;

    PoinRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void tambah(Long customerId, int poin) {
        jdbc.sql("""
                INSERT INTO poin (customer_id, total) VALUES (?, ?)
                ON CONFLICT (customer_id) DO UPDATE SET total = poin.total + excluded.total""")
                .params(customerId, poin).update();
    }
}
