package lab.idp.toko.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// SQL langsung lewat JdbcClient. Ikut transaksi yang sedang aktif; kalau tidak ada, autocommit.
@Repository
public class StokRepository {

    private final JdbcClient jdbc;

    StokRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // Kurangi stok secara atomic (3-07 K3). false berarti stok tidak cukup.
    public boolean kurangi(String produk, int jumlah) {
        return jdbc.sql("UPDATE stok SET sisa = sisa - ? WHERE produk = ? AND sisa >= ?")
                .params(jumlah, produk, jumlah).update() == 1;
    }
}
