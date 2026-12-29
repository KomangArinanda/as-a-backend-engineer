package lab.idp.toko;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AdminController {

    private final JdbcTemplate jdbc;
    private final byte[] kunci;

    public AdminController(JdbcTemplate jdbc, @Value("${lab.kunci-admin}") String kunci) {
        this.jdbc = jdbc;
        this.kunci = kunci.getBytes(StandardCharsets.UTF_8);
    }

    @GetMapping("/api/admin/ringkasan")
    Map<String, Object> ringkasan(@RequestHeader(value = "X-Admin-Key", defaultValue = "") String dikirim) {
        if (kunci.length == 0 || !MessageDigest.isEqual(kunci, dikirim.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return jdbc.queryForMap("SELECT count(*) AS pesanan, sum(total) AS omzet FROM pesanan");
    }
}
