package lab.idp.toko;

import com.zaxxer.hikari.HikariDataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

// Dua pool: satu ke primary, satu ke replica.
@Configuration
public class DatabaseConfig {

    @Value("${lab.db.password}") String password;
    @Value("${lab.pool.ukuran}") int ukuran;

    @Bean
    @Primary
    HikariDataSource sumberPrimary(@Value("${lab.primary.url}") String url) {
        return buat("primary", url);
    }

    @Bean
    HikariDataSource sumberReplica(@Value("${lab.replica.url}") String url) {
        return buat("replica", url);
    }

    @Bean
    JdbcTemplate primary(@Qualifier("sumberPrimary") HikariDataSource sumber) {
        return new JdbcTemplate(sumber);
    }

    @Bean
    JdbcTemplate replica(@Qualifier("sumberReplica") HikariDataSource sumber) {
        return new JdbcTemplate(sumber);
    }

    private HikariDataSource buat(String nama, String url) {
        HikariDataSource sumber = new HikariDataSource();
        sumber.setPoolName(nama);
        sumber.setJdbcUrl(url);
        sumber.setUsername("idp");
        sumber.setPassword(password);
        sumber.setMaximumPoolSize(ukuran);
        sumber.setConnectionTimeout(10000);
        return sumber;
    }
}
