package lab.idp.kuota;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApiController {

    private final PembatasService pembatas;
    private final RekapService rekap;

    public ApiController(PembatasService pembatas, RekapService rekap) {
        this.pembatas = pembatas;
        this.rekap = rekap;
    }

    // Di lab, nama user diambil dari header X-User agar mudah dicoba.
    @GetMapping("/api/katalog")
    public ResponseEntity<String> katalog(@RequestHeader("X-User") String user) {
        if (!pembatas.izinkan(user)) {
            return ResponseEntity.status(429).body("terlalu banyak request");
        }
        return ResponseEntity.ok("daftar menu");
    }

    // kerja = lama job dalam milidetik, untuk meniru pekerjaan yang lambat.
    @PostMapping("/api/job/rekap")
    public Map<String, Object> jalankanRekap(@RequestParam(defaultValue = "1000") long kerja)
            throws InterruptedException {
        return rekap.jalankan(kerja);
    }
}
