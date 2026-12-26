package lab.idp.notif;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Configuration
class StrukConfig {
    @Bean
    ThreadPoolTaskExecutor strukExecutor() {
        ThreadPoolTaskExecutor e = new ThreadPoolTaskExecutor();
        e.setCorePoolSize(1);
        e.setMaxPoolSize(1);
        e.setQueueCapacity(100);
        e.setThreadNamePrefix("struk-");
        return e;
    }
}

@RestController
class StrukController {
    private static final Logger log = LoggerFactory.getLogger(StrukController.class);
    private final ThreadPoolTaskExecutor executor;

    StrukController(ThreadPoolTaskExecutor strukExecutor) {
        this.executor = strukExecutor;
    }

    @PostMapping("/struk")
    @ResponseStatus(HttpStatus.ACCEPTED)
    String kirim(@RequestParam int jumlah) {
        for (int i = 1; i <= Math.min(jumlah, 100); i++) {
            int no = i;
            executor.execute(() -> {
                try {
                    Thread.sleep(200);
                    log.info("struk terkirim no={}", no);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        return "diterima " + jumlah;
    }
}
