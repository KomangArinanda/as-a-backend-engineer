package lab.idp.toko;

import java.security.Principal;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProfilController {

    private final JdbcTemplate jdbc;

    public ProfilController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/profil")
    Map<String, Object> profil(Principal siapa) {
        // ISI 3: kirim hanya kolom yang memang dibutuhkan layar profil (nama dan email).
        return jdbc.queryForMap("SELECT * FROM pengguna WHERE nama = ?", siapa.getName());
    }
}
