package lab.idp.katalog;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Kontrak service katalog: bentuk JSON di bawah ini yang dijanjikan kepada service lain. */
@RestController
class ProdukController {
    record Produk(long id, String nama, int harga, int stok, String estimasiKirim) {
    }

    private final JdbcTemplate jdbc;
    private final GudangClient gudang;

    ProdukController(JdbcTemplate jdbc, GudangClient gudang) {
        this.jdbc = jdbc;
        this.gudang = gudang;
    }

    @GetMapping("/api/produk/{id}")
    Produk produk(@PathVariable long id) {
        Produk p = jdbc.query("SELECT id, nama, harga, stok FROM produk WHERE id = ?",
                        (rs, n) -> new Produk(rs.getLong("id"), rs.getString("nama"),
                                rs.getInt("harga"), rs.getInt("stok"), null), id)
                .stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new Produk(p.id(), p.nama(), p.harga(), p.stok(), gudang.estimasi());
    }

    @PostMapping("/api/produk/{id}/kurangi")
    void kurangi(@PathVariable long id, @RequestParam int jumlah) {
        int baris = jdbc.update("UPDATE produk SET stok = stok - ? WHERE id = ? AND stok >= ?",
                jumlah, id, jumlah);
        if (baris == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "stok tidak cukup");
        }
    }
}
