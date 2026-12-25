package lab.idp.order.repository;

import java.math.BigDecimal;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class StokRepository {

    private final JdbcClient jdbc;

    StokRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public BigDecimal harga(String produk) {
        return jdbc.sql("SELECT harga FROM stok WHERE produk = ?")
                .param(produk).query(BigDecimal.class).single();
    }

    public boolean kurangi(String produk, int jumlah) {
        return jdbc.sql("UPDATE stok SET sisa = sisa - ? WHERE produk = ? AND sisa >= ?")
                .params(jumlah, produk, jumlah).update() == 1;
    }
}
