package lab.idp.toko;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Meniru pekerjaan awal (mengisi cache harga). Selama belum selesai, aplikasi belum bisa melayani. */
@Component
public class Pemanasan implements ApplicationRunner {
    private final Duration lama;
    private volatile boolean selesai;

    Pemanasan(@Value("${app.pemanasan}") Duration lama) {
        this.lama = lama;
    }

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        Thread.sleep(lama);
        selesai = true;
    }

    void wajibSelesai() {
        if (!selesai) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "pemanasan belum selesai");
        }
    }
}
