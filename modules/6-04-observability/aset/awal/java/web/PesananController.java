package lab.idp.pesanan.web;

import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class PesananController {
    private static final Logger log = LoggerFactory.getLogger(PesananController.class);
    private static final Set<String> METODE = Set.of("qris", "kartu", "transfer");

    private final JdbcTemplate jdbc;

    PesananController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    record PesananBaru(String email, String nomorKartu, String metode, long total) {
    }

    @PostMapping("/pesanan")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> buat(@RequestBody PesananBaru baru, @RequestParam(defaultValue = "0") long jeda)
            throws InterruptedException {
        log.info("pesanan diterima {}", baru);
        if (baru.metode() == null || !METODE.contains(baru.metode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "metode tidak dikenal");
        }
        // jeda meniru gateway pembayaran yang lambat, total=13 meniru gateway yang menolak
        Thread.sleep(Math.min(jeda, 10_000));
        if (baru.total() == 13) {
            throw new IllegalStateException("gateway pembayaran menolak");
        }
        Long id = jdbc.queryForObject("insert into pesanan(metode, total) values (?, ?) returning id",
                Long.class, baru.metode(), baru.total());
        log.info("pesanan tersimpan id={}", id);
        return Map.of("id", id);
    }
}
