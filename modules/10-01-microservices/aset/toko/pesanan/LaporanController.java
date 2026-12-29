package lab.idp.toko.pesanan;

import java.util.List;
import java.util.Map;

import lab.idp.toko.katalog.KatalogApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Laporan penjualan: angka dari tabel pesanan, nama produk dari katalog. */
@RestController
class LaporanController {
    private final KatalogApi katalog;
    private final JdbcTemplate jdbc;

    LaporanController(KatalogApi katalog, JdbcTemplate jdbc) {
        this.katalog = katalog;
        this.jdbc = jdbc;
    }

    @GetMapping("/api/laporan")
    List<Map<String, Object>> laporan() {
        return jdbc.query("SELECT produk_id, sum(jumlah) AS terjual FROM pesanan GROUP BY produk_id ORDER BY produk_id",
                (rs, n) -> Map.of(
                        "nama", katalog.produk(rs.getLong("produk_id")).nama(),
                        "terjual", rs.getInt("terjual")));
    }
}
