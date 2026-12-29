package lab.idp.toko;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ProdukRepository {

    private final JdbcClient jdbc;

    public ProdukRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Produk> cari(long id) {
        return jdbc.sql("SELECT p.id, p.nama, p.harga, coalesce(sum(s.jumlah), 0) AS terjual FROM produk p LEFT JOIN penjualan s ON s.produk_id = p.id WHERE p.id = :id GROUP BY p.id")
                .param("id", id)
                .query(Produk.class)
                .optional();
    }

    public int ubahHarga(long id, BigDecimal harga) {
        return jdbc.sql("UPDATE produk SET harga = :harga WHERE id = :id")
                .param("harga", harga)
                .param("id", id)
                .update();
    }
}
