package lab.idp.toko;

import java.security.Principal;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CariController {

    private final JdbcTemplate jdbc;

    public CariController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/cari")
    List<Map<String, Object>> cari(@RequestParam String kata, Principal siapa) {
        // ISI 2: teks dari pengguna tidak boleh menjadi bagian dari perintah SQL.
        String sql = "SELECT id, barang, total FROM pesanan WHERE pemilik = '" + siapa.getName()
                + "' AND barang LIKE '%" + kata + "%' ORDER BY id";
        return jdbc.queryForList(sql);
    }
}
