package lab.idp.toko;

import java.security.Principal;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AlamatController {

    private final JdbcTemplate jdbc;

    public AlamatController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/alamat/{id}")
    Map<String, Object> satu(@PathVariable long id, Principal siapa) {
        // siapa.getName() berisi nama pengguna yang sudah login.
        // ISI 1: pastikan alamat ini milik pengguna yang meminta.
        var hasil = jdbc.queryForList("SELECT id, jalan FROM alamat WHERE id = ?", id);
        if (hasil.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return hasil.get(0);
    }
}
