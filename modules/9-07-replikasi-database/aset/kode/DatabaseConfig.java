package lab.idp.toko;

import com.zaxxer.hikari.HikariDataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

// Sudah lengkap. Aplikasi ini memegang DUA pool: satu ke primary, satu ke replica.
@Configuration
public class DatabaseConfig {

    @Bean
    @Primary
    HikariDataSource sumberPrimary(@Value("${lab.primary.url}") String url,
                                   @Value("${lab.db.password}") String password) {
        return buat("primary", url, password);
    }

    @Bean
    HikariDataSource sumberReplica(@Value("${lab.replica.url}") String url,
                                   @Value("${lab.db.password}") String password) {
        return buat("replica", url, password);
    }

    @Bean
    JdbcTemplate primary(@Qualifier("sumberPrimary") HikariDataSource sumber) {
        return new JdbcTemplate(sumber);
    }

    @Bean
    JdbcTemplate replica(@Qualifier("sumberReplica") HikariDataSource sumber) {
        return new JdbcTemplate(sumber);
    }

    private HikariDataSource buat(String nama, String url, String password) {
        HikariDataSource sumber = new HikariDataSource();
        sumber.setPoolName(nama);
        sumber.setJdbcUrl(url);
        sumber.setUsername("idp");
        sumber.setPassword(password);
        sumber.setMaximumPoolSize(3);
        // Bila server tidak menjawab, menyerah sesudah 2 detik.
        sumber.setConnectionTimeout(2000);
        return sumber;
    }
}
