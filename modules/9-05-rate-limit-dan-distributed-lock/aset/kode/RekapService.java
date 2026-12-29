package lab.idp.kuota;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

// Job rekap: menghitung total porsi terjual, lalu menyimpannya ke tabel rekap.
@Service
public class RekapService {

    private static final Logger log = LoggerFactory.getLogger(RekapService.class);

    private final KunciService kunci;
    private final JdbcTemplate jdbc;
    private final Duration ttl;
    private final String instance;

    public RekapService(KunciService kunci, JdbcTemplate jdbc,
            @Value("${lab.lock.ttl}") Duration ttl,
            @Value("${server.port}") String port) {
        this.kunci = kunci;
        this.jdbc = jdbc;
        this.ttl = ttl;
        this.instance = port;
    }

    public Map<String, Object> jalankan(long kerjaMs) throws InterruptedException {
        String pemilik = instance + ":" + UUID.randomUUID();
        long token = kunci.ambil("rekap", pemilik, ttl);
        Map<String, Object> jawaban = new LinkedHashMap<>();
        jawaban.put("instance", instance);
        if (token == 0) {
            jawaban.put("hasil", "dilewati");
            return jawaban;
        }
        try {
            Long total = jdbc.queryForObject("SELECT coalesce(sum(jumlah), 0) FROM penjualan", Long.class);
            log.info("token {} membaca total {}", token, total);
            Thread.sleep(kerjaMs); // meniru pekerjaan yang lama
            int baris = jdbc.update("UPDATE rekap SET total = ?, oleh = ? WHERE id = 1", total, instance);
            log.info("token {} menulis total {}, baris berubah {}", token, total, baris);
            jawaban.put("hasil", baris == 1 ? "disimpan" : "ditolak");
            jawaban.put("total", total);
            jawaban.put("token", token);
            return jawaban;
        } finally {
            kunci.lepas("rekap", pemilik);
        }
    }
}
