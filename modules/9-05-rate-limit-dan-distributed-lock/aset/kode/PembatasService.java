package lab.idp.kuota;

import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

// Berkas ini sudah lengkap. Aturan token bucket ada di ember.lua.
@Service
public class PembatasService {

    private final StringRedisTemplate redis;
    private final RedisScript<Long> ember = RedisScript.of(new ClassPathResource("ember.lua"), Long.class);
    private final int kapasitas;
    private final Duration jeda;

    public PembatasService(StringRedisTemplate redis,
            @Value("${lab.kuota.kapasitas}") int kapasitas,
            @Value("${lab.kuota.jeda}") Duration jeda) {
        this.redis = redis;
        this.kapasitas = kapasitas;
        this.jeda = jeda;
    }

    public boolean izinkan(String user) {
        Long hasil = redis.execute(ember, List.of("kuota:" + user),
                String.valueOf(kapasitas), String.valueOf(jeda.toMillis()));
        return hasil != null && hasil == 1;
    }
}
