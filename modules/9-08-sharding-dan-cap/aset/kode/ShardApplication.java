package lab.idp.toko;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

// Sudah lengkap. Konfigurasi database otomatis dimatikan karena ada dua shard.
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class ShardApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShardApplication.class, args);
    }
}
