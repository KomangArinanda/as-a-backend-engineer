package lab.idp.toko;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TokoApplication {
    public static void main(String[] args) {
        SpringApplication.run(TokoApplication.class, args);
    }
}
