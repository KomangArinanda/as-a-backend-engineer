package lab.idp.notif;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Configuration
class LampiranConfig {
    @Bean
    ThreadPoolTaskExecutor lampiranExecutor() {
        ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
        e.setCorePoolSize(2);
        e.setMaxPoolSize(8);
        e.setThreadNamePrefix("lampiran-");
        return e;
    }
}

@RestController
class LampiranController {
    private final ThreadPoolTaskExecutor executor;

    LampiranController(ThreadPoolTaskExecutor lampiranExecutor) {
        this.executor = lampiranExecutor;
    }

    @PostMapping("/lampiran")
    @ResponseStatus(HttpStatus.ACCEPTED)
    String kirim(@RequestParam int jumlah) {
        for (int i = 0; i < Math.min(jumlah, 200); i++) {
            byte[] isi = new byte[512 * 1024];
            executor.execute(() -> {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                isi[0] = 1;
            });
        }
        return "diterima " + jumlah;
    }
}
