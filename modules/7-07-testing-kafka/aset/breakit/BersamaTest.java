package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Dua tes yang berbagi topik dan group. Dipakai Break-it 2. */
class BersamaTest extends DasarTes {
    static final String TOPIK = "t-bersama", GROUP = "g-bersama";

    @BeforeEach
    void topik() {
        admin.createOrModifyTopics(new NewTopic(TOPIK, 1, (short) 1));
    }

    @Test
    void order_pertama_diproses_sekali() throws Exception {
        mulaiKonsumen(TOPIK, GROUP);
        kirim(TOPIK, "o-1");
        await().atMost(Duration.ofSeconds(15)).until(() -> terkomit(GROUP, TOPIK) == 1);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
    }

    @Test
    void order_kedua_diproses_sekali() throws Exception {
        mulaiKonsumen(TOPIK, GROUP);
        kirim(TOPIK, "o-2");
        await().atMost(Duration.ofSeconds(15)).until(() -> terkomit(GROUP, TOPIK) == 1);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
    }
}
