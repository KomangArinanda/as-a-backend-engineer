package lab.idp.toko;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class VoucherService {

    private static final int JATAH = 5;
    private final StringRedisTemplate redis;
    private final JdbcTemplate db;

    public VoucherService(StringRedisTemplate redis, @Qualifier("primary") JdbcTemplate db) {
        this.redis = redis;
        this.db = db;
    }

    // Paling banyak JATAH klaim per pembeli per menit.
    public boolean klaim(String pembeli) {
        String kunci = "klaim:" + pembeli;
        String isi = redis.opsForValue().get(kunci);
        int sudah = isi == null ? 0 : Integer.parseInt(isi);
        if (sudah >= JATAH) {
            return false;
        }
        Boolean aktif = db.queryForObject("SELECT aktif FROM voucher WHERE kode = 'HEMAT'", Boolean.class);
        if (!aktif) {
            return false;
        }
        redis.opsForValue().set(kunci, String.valueOf(sudah + 1), Duration.ofMinutes(1));
        db.update("INSERT INTO klaim (pembeli) VALUES (?)", pembeli);
        return true;
    }
}
