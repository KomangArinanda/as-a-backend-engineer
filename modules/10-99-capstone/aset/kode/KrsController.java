package lab.idp.krs;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Sudah lengkap. Anda tidak perlu mengubah berkas ini.
@RestController
public class KrsController {

    private final PendaftaranService layanan;
    private final JdbcTemplate jdbc;

    public KrsController(PendaftaranService layanan, JdbcTemplate jdbc) {
        this.layanan = layanan;
        this.jdbc = jdbc;
    }

    @GetMapping("/api/kelas")
    public List<Map<String, Object>> daftarKelas() {
        return jdbc.queryForList("SELECT id, nama, kuota, terisi FROM kelas ORDER BY id LIMIT 300");
    }

    @GetMapping("/api/krs")
    public List<Map<String, Object>> krsSaya(@RequestHeader("X-Mahasiswa") String mahasiswa) {
        return jdbc.queryForList("SELECT kelas_id FROM pendaftaran WHERE mahasiswa = ? ORDER BY kelas_id", mahasiswa);
    }

    // X-Mahasiswa adalah penyederhanaan lab. Sistem nyata mengambil identitas dari token.
    @PostMapping("/api/krs")
    public ResponseEntity<Map<String, String>> ambil(@RequestHeader("X-Mahasiswa") String mahasiswa,
                                                     @RequestParam("kelas") int kelas) {
        PendaftaranService.Hasil hasil = layanan.ambil(mahasiswa, kelas);
        if (hasil == null) {
            return jawab(501, "belum-dibuat");
        }
        return switch (hasil) {
            case DIAMBIL -> jawab(200, "diambil");
            case SUDAH -> jawab(200, "sudah");
            case PENUH -> jawab(409, "penuh");
            case TIDAK_ADA -> jawab(404, "tidak-ada");
        };
    }

    private static ResponseEntity<Map<String, String>> jawab(int status, String hasil) {
        return ResponseEntity.status(status).body(Map.of("hasil", hasil));
    }
}
