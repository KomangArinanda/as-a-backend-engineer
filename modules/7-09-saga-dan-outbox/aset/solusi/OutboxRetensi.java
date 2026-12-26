package lab.idp.checkout;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Menghapus baris outbox yang sudah terkirim dan lebih tua dari lab.retensi-detik. Baris belum terkirim tidak pernah dihapus. */
@Component
@ConditionalOnProperty("lab.retensi-detik")
class OutboxRetensi {
    private static final Logger log = LoggerFactory.getLogger(OutboxRetensi.class);
    private final JdbcClient jdbc;
    private final long detik;

    OutboxRetensi(JdbcClient jdbc, @Value("${lab.retensi-detik}") long detik) {
        this.jdbc = jdbc;
        this.detik = detik;
    }

    @Scheduled(fixedDelayString = "${lab.retensi-ms:60000}")
    void bersihkan() {
        int n = jdbc.sql("DELETE FROM outbox WHERE sent_at IS NOT NULL AND sent_at < now() - make_interval(secs => :d)")
                .param("d", detik).update();
        if (n > 0) log.info("outbox: {} baris terkirim dihapus", n);
    }
}
