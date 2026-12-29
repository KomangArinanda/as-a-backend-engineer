package lab.idp.kasir;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootApplication
public class KasirApplication {

    public static void main(String[] args) {
        SpringApplication.run(KasirApplication.class, args);
    }

    // Saat start, aplikasi mencoba database sekali. Bila gagal, aplikasi berhenti.
    @Bean
    ApplicationRunner periksaDatabase(JdbcTemplate jdbc) {
        return args -> {
            jdbc.queryForObject("SELECT 1", Integer.class);
            System.out.println("DATABASE SIAP");
        };
    }
}
