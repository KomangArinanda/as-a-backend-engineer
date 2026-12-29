package lab.idp.toko;

import java.util.List;

import com.zaxxer.hikari.HikariDataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

// Sudah lengkap. Daftar shard: posisi 0 menuju s0, posisi 1 menuju s1.
@Configuration
public class ShardConfig {

    @Bean
    Shards shards(@Value("${lab.shard0.url}") String url0,
                  @Value("${lab.shard1.url}") String url1,
                  @Value("${lab.db.password}") String password) {
        return new Shards(List.of(buat("s0", url0, password), buat("s1", url1, password)));
    }

    private JdbcTemplate buat(String nama, String url, String password) {
        HikariDataSource sumber = new HikariDataSource();
        sumber.setPoolName(nama);
        sumber.setJdbcUrl(url);
        sumber.setUsername("idp");
        sumber.setPassword(password);
        sumber.setMaximumPoolSize(3);
        // Bila tidak ada sambungan yang bebas, menyerah sesudah 2 detik.
        sumber.setConnectionTimeout(2000);
        return new JdbcTemplate(sumber);
    }

    public record Shards(List<JdbcTemplate> semua) {
    }
}
