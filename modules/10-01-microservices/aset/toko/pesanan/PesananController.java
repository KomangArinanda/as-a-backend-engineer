package lab.idp.toko.pesanan;

import java.util.List;
import java.util.Map;

import lab.idp.toko.katalog.KatalogApi;
import lab.idp.toko.katalog.KatalogException;
import lab.idp.toko.katalog.Produk;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestController
class PesananController {
    private final KatalogApi katalog;
    private final JdbcTemplate jdbc;

    PesananController(KatalogApi katalog, JdbcTemplate jdbc) {
        this.katalog = katalog;
        this.jdbc = jdbc;
    }

    /** gagal=true adalah alat lab: meniru aplikasi yang error sesudah stok dikurangi. */
    @Transactional
    @PostMapping("/api/pesanan")
    Map<String, Object> pesan(@RequestParam long produk, @RequestParam int jumlah,
                              @RequestParam(defaultValue = "false") boolean gagal) {
        Produk p = katalog.produk(produk);
        katalog.kurangiStok(produk, jumlah);
        if (gagal) {
            throw new IllegalStateException("gagal buatan sesudah stok dikurangi");
        }
        int total = p.harga() * jumlah;
        Long id = jdbc.queryForObject(
                "INSERT INTO pesanan (produk_id, jumlah, total) VALUES (?, ?, ?) RETURNING id",
                Long.class, produk, jumlah, total);
        return Map.of("pesanan", id, "total", total);
    }

    @GetMapping("/api/pesanan")
    List<Map<String, Object>> daftar() {
        return jdbc.queryForList("SELECT id, produk_id, jumlah, total FROM pesanan ORDER BY id");
    }
}

@RestControllerAdvice
class Penanganan {
    @ExceptionHandler(KatalogException.class)
    ResponseEntity<Map<String, String>> katalog(KatalogException e) {
        return ResponseEntity.status(e.status).body(Map.of("error", e.getMessage()));
    }
}
