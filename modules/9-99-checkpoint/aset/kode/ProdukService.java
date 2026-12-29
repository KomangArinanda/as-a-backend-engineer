package lab.idp.toko;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ProdukService {

    private static final Logger log = LoggerFactory.getLogger(ProdukService.class);
    private final JdbcTemplate db;
    private final StringRedisTemplate redis;

    public ProdukService(@Qualifier("primary") JdbcTemplate db, StringRedisTemplate redis) {
        this.db = db;
        this.redis = redis;
    }

    // Halaman produk: nama, harga, dan jumlah terjual.
    public String halaman(int id) {
        String kunci = "produk:" + id;
        String tersimpan = redis.opsForValue().get(kunci);
        if (tersimpan != null) {
            return tersimpan;
        }
        String hasil = hitung(id);
        redis.opsForValue().set(kunci, hasil, Duration.ofMinutes(10));
        return hasil;
    }

    // Hitungan ini sengaja berat (sekitar 0,4 detik), seperti laporan sungguhan.
    private String hitung(int id) {
        log.info("HITUNG produk {}", id);
        return db.queryForObject("""
                SELECT json_build_object('id', p.id, 'nama', p.nama, 'harga', p.harga,
                         'terjual', (SELECT count(*) FROM pesanan WHERE produk_id = p.id))::text
                FROM produk p, pg_sleep(0.4) WHERE p.id = ?""", String.class, id);
    }

    public void ubahHarga(int id, int harga) {
        db.update("UPDATE produk SET harga = ? WHERE id = ?", harga, id);
        redis.delete("harga:" + id);
    }
}
