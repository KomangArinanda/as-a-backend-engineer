package lab.idp.kuota;

import java.time.Duration;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

// Berkas ini sudah lengkap. Aturan lock ada di ambil.lua dan lepas.lua.
@Service
public class KunciService {

    private final StringRedisTemplate redis;
    private final RedisScript<Long> ambil = RedisScript.of(new ClassPathResource("ambil.lua"), Long.class);
    private final RedisScript<Long> lepas = RedisScript.of(new ClassPathResource("lepas.lua"), Long.class);

    public KunciService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** Mengembalikan nomor token (lebih dari 0) bila lock didapat, atau 0 bila tidak. */
    public long ambil(String nama, String pemilik, Duration ttl) {
        Long token = redis.execute(ambil, List.of("lock:" + nama, "fence:" + nama),
                pemilik, String.valueOf(ttl.toMillis()));
        return token == null ? 0 : token;
    }

    public void lepas(String nama, String pemilik) {
        redis.execute(lepas, List.of("lock:" + nama), pemilik);
    }
}
