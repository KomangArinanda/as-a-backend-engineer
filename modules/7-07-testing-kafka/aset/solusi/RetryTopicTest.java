package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** @RetryableTopic: percobaan ulang lewat topik retry, partisi utama tidak menunggu. */
@SpringBootTest(properties = {"spring.kafka.listener.auto-startup=true", "lab.retry=topik", "lab.gagal-order=o-sementara", "lab.gagal-sampai=2"})
class RetryTopicTest extends DasarTes {
    static final String TOPIK = "t-rt-" + UUID.randomUUID().toString().substring(0, 8);

    @DynamicPropertySource
    static void topik(DynamicPropertyRegistry r) {
        r.add("lab.topik", () -> TOPIK);
        r.add("lab.group", () -> "g-" + TOPIK);
    }

    @Test
    void record_sehat_tidak_menunggu_dan_poison_sukses_lewat_topik_retry() throws Exception {
        kirim(TOPIK, "o-sementara");
        kirim(TOPIK, "o-1");
        await().atMost(Duration.ofSeconds(30)).until(() -> baris("SELECT count(*) FROM fulfillment WHERE order_id = 'o-1'") == 1);
        assertThat(baris("SELECT count(*) FROM fulfillment WHERE order_id = 'o-sementara'")).isZero(); // masih menunggu giliran retry
        await().atMost(Duration.ofSeconds(30)).until(() -> baris("SELECT count(*) FROM fulfillment WHERE order_id = 'o-sementara'") == 1);
    }
}
