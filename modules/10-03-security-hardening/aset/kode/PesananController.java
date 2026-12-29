package lab.idp.toko;

import java.security.Principal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class PesananController {

    // Daftar pilihan urutan yang diizinkan: kata dari pengguna -> nama kolom asli.
    private static final Map<String, String> URUTAN = Map.of("id", "id", "total", "total", "tanggal", "dibuat");

    private final JdbcTemplate jdbc;

    public PesananController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/pesanan")
    List<Map<String, Object>> daftar(@RequestParam(defaultValue = "id") String urut, Principal siapa) {
        String kolom = URUTAN.get(urut);
        if (kolom == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return jdbc.queryForList("SELECT id, barang, total FROM pesanan WHERE pemilik = ? ORDER BY " + kolom,
                siapa.getName());
    }

    @GetMapping("/api/pesanan/{id}")
    Map<String, Object> satu(@PathVariable long id, Principal siapa) {
        var hasil = jdbc.queryForList("SELECT id, barang, total FROM pesanan WHERE id = ? AND pemilik = ?", id,
                siapa.getName());
        if (hasil.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return hasil.get(0);
    }
}
