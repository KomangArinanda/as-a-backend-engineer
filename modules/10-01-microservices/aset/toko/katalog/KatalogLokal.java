package lab.idp.toko.katalog;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Versi monolit: katalog adalah modul di dalam aplikasi yang sama. */
@Component
@ConditionalOnProperty(name = "katalog.mode", havingValue = "lokal", matchIfMissing = true)
class KatalogLokal implements KatalogApi {
    private final JdbcTemplate jdbc;

    KatalogLokal(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Produk produk(long id) {
        return jdbc.query("SELECT id, nama, harga, stok FROM produk WHERE id = ?",
                        (rs, n) -> new Produk(rs.getLong("id"), rs.getString("nama"),
                                rs.getInt("harga"), rs.getInt("stok"), "2 hari"), id)
                .stream().findFirst()
                .orElseThrow(() -> new KatalogException(404, "produk tidak ada"));
    }

    @Override
    public void kurangiStok(long id, int jumlah) {
        int baris = jdbc.update("UPDATE produk SET stok = stok - ? WHERE id = ? AND stok >= ?",
                jumlah, id, jumlah);
        if (baris == 0) {
            throw new KatalogException(409, "stok tidak cukup");
        }
    }
}
