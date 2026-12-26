package lab.idp.notif.notifikasi;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Pengirim email palsu: lambat, dan selalu gagal untuk id 13. Jangan diubah. */
@Component
public class PengirimEmail {

    private static final Logger log = LoggerFactory.getLogger(PengirimEmail.class);
    private final long lamaMs;

    public PengirimEmail(@Value("${lab.email.lama-ms:500}") long lamaMs) {
        this.lamaMs = lamaMs;
    }

    public void kirim(long id) {
        try {
            Thread.sleep(lamaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("terputus id={}", id);
            throw new IllegalStateException("pengiriman terputus");
        }
        if (id == 13) {
            throw new IllegalStateException("server email menolak id=13");
        }
        log.info("terkirim id={}", id);
    }
}
