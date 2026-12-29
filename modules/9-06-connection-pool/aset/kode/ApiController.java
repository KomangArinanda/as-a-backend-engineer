package lab.idp.kasir;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApiController {

    private final JdbcTemplate jdbc;
    private final BayarService bayar;
    private final LaporanService laporan;

    public ApiController(JdbcTemplate jdbc, BayarService bayar, LaporanService laporan) {
        this.jdbc = jdbc;
        this.bayar = bayar;
        this.laporan = laporan;
    }

    // Query yang lebih banyak menunggu: pg_sleep membuat database diam 0,05 detik.
    @GetMapping("/api/produk")
    public List<Map<String, Object>> produk() {
        jdbc.execute("SELECT pg_sleep(0.05)");
        return jdbc.queryForList("SELECT id, nama FROM produk ORDER BY id");
    }

    // Query yang lebih banyak menghitung: memakai CPU database.
    @GetMapping("/api/hitung")
    public Map<String, Object> hitung() {
        Long total = jdbc.queryForObject("SELECT sum(x) FROM generate_series(1, 100000) AS x", Long.class);
        return Map.of("total", total);
    }

    @PostMapping("/api/bayar")
    public Map<String, Object> bayar() {
        bayar.bayar(10_000);
        return Map.of("status", "lunas");
    }

    @GetMapping("/api/laporan")
    public Map<String, Object> laporan() throws SQLException {
        return Map.of("jumlahPembayaran", laporan.hitungPembayaran());
    }
}
