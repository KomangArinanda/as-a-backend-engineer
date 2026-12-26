package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class IdempotenTest extends DasarTes {

    @Test
    void event_ganda_menghasilkan_satu_efek() throws Exception {
        String topik = topikBaru(1), group = groupBaru();
        mulaiKonsumen(topik, group);
        kirim(topik, "o-1");
        kirim(topik, "o-1"); // eventId sama: diturunkan dari orderId
        await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
        assertThat(baris("SELECT count(*) FROM processed_event")).isEqualTo(1);
    }

    @Test
    void dua_order_berbeda_menghasilkan_dua_efek() throws Exception {
        String topik = topikBaru(1), group = groupBaru();
        mulaiKonsumen(topik, group);
        kirim(topik, "o-1");
        kirim(topik, "o-2");
        await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(2);
    }

    @Test
    void duplikat_di_partisi_berbeda_tetap_satu_efek() throws Exception {
        String topik = topikBaru(2), group = groupBaru();
        mulaiKonsumen(topik, group);
        var e = EventEnvelope.orderCreated(new OrderCreatedEvent("o-9", "c-1", 25_000), 1);
        kafka.send(topik, 0, "o-9", e).get();
        kafka.send(topik, 1, "o-9", e).get();
        await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
    }

    @Test
    void tiga_salinan_di_dua_partisi_tetap_satu_efek() throws Exception {
        String topik = topikBaru(2), group = groupBaru();
        mulaiKonsumen(topik, group);
        var e = EventEnvelope.orderCreated(new OrderCreatedEvent("o-7", "c-1", 25_000), 1);
        kafka.send(topik, 0, "o-7", e).get();
        kafka.send(topik, 1, "o-7", e).get();
        kafka.send(topik, 0, "o-7", e).get();
        await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 3);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
    }
}
