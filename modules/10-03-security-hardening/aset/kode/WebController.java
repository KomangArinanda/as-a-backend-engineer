package lab.idp.toko;

import java.security.Principal;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WebController {

    private final JdbcTemplate jdbc;

    public WebController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Halaman web asli menaruh token ini di dalam form. Di lab, curl memintanya dari sini.
    @GetMapping("/web/token")
    String token(CsrfToken token) {
        return token == null ? "-" : token.getToken();
    }

    @PostMapping("/web/email")
    String gantiEmail(@RequestParam String email, Principal siapa) {
        jdbc.update("UPDATE pengguna SET email = ? WHERE nama = ?", email, siapa.getName());
        return "email diganti";
    }

    @GetMapping("/web/email")
    String email(Principal siapa) {
        return jdbc.queryForObject("SELECT email FROM pengguna WHERE nama = ?", String.class, siapa.getName());
    }
}
