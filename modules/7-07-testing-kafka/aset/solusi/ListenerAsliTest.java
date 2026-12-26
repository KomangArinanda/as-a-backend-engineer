package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Satu-satunya tes yang memakai @KafkaListener asli (PemrosesPesanan), dengan topik dan group unik untuk konteks ini. */
@SpringBootTest(properties = "spring.kafka.listener.auto-startup=true")
class ListenerAsliTest extends DasarTes {
    static final String TOPIK = "t-asli-" + UUID.randomUUID().toString().substring(0, 8);
    static final String GROUP = "g-asli-" + UUID.randomUUID().toString().substring(0, 8);

    @DynamicPropertySource
    static void topik(DynamicPropertyRegistry r) {
        r.add("lab.topik", () -> TOPIK);
        r.add("lab.group", () -> GROUP);
    }

    @Test
    void listener_asli_memproses_event_dan_meng_ack() throws Exception {
        kirim(TOPIK, "o-1");
        await().atMost(Duration.ofSeconds(30)).until(() -> baris("SELECT count(*) FROM fulfillment") == 1);
        await().atMost(Duration.ofSeconds(10)).until(() -> terkomit(GROUP, TOPIK) == 1);
        assertThat(baris("SELECT count(*) FROM processed_event")).isEqualTo(1);
    }
}
