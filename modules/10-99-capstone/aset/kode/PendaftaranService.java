package lab.idp.krs;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PendaftaranService {

    public enum Hasil { DIAMBIL, SUDAH, PENUH, TIDAK_ADA }

    private final JdbcTemplate jdbc;

    public PendaftaranService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Seluruh isi method ini berjalan dalam satu transaksi (modul 4-08).
    @Transactional
    public Hasil ambil(String mahasiswa, int kelasId) {
        // TODO Anda: kembalikan salah satu Hasil sesuai janji di KEBUTUHAN.md.
        // Contoh cara memakai jdbc:
        //   List<Map<String, Object>> baris = jdbc.queryForList("SELECT ... WHERE id = ?", kelasId);
        //   Integer jumlah = jdbc.queryForObject("SELECT count(*) FROM ... WHERE ...", Integer.class, mahasiswa);
        //   jdbc.update("INSERT INTO ... VALUES (?, ?)", mahasiswa, kelasId);
        return null;
    }
}
