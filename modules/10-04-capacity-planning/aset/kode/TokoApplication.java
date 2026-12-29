package lab.idp.toko;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class TokoApplication {
    public static void main(String[] args) {
        SpringApplication.run(TokoApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void siap() {
        System.out.println("APLIKASI SIAP");
    }
}
