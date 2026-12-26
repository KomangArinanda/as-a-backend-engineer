package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"lab.retry=dlq", "lab.gagal-order=o-racun", "lab.backoff-awal-ms=100", "lab.backoff-total-ms=500"})
class DlqTest extends DasarTes {

    private static String header(ConsumerRecord<String, String> r, String nama) {
        var h = r.headers().lastHeader(nama);
        return h == null ? null : new String(h.value(), StandardCharsets.UTF_8);
    }

    @Test
    void record_beracun_masuk_dlq_dan_record_sehat_tetap_diproses() throws Exception {
        String topik = topikBaru(1), group = groupBaru();
        mulaiKonsumen(topik, group);
        kirim(topik, "o-1");
        kirim(topik, "o-racun");
        kirim(topik, "o-2");
        await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 3);
        assertThat(jdbc.queryForList("SELECT order_id FROM fulfillment ORDER BY id", String.class)).containsExactly("o-1", "o-2");
        assertThat(baris("SELECT count(*) FROM processed_event")).isEqualTo(2); // efek dan dedup sama-sama di-rollback untuk poison
        var dlq = baca(topik + ".DLQ", 1);
        assertThat(dlq).hasSize(1);
        assertThat(dlq.get(0).key()).isEqualTo("o-racun");
        assertThat(header(dlq.get(0), "kafka_dlt-original-topic")).isEqualTo(topik);
        assertThat(header(dlq.get(0), "kafka_dlt-exception-cause-fqcn")).endsWith("IllegalStateException");
    }

    @Test
    void poison_sebagai_record_terakhir_tetap_ter_commit() throws Exception {
        String topik = topikBaru(1), group = groupBaru();
        mulaiKonsumen(topik, group);
        kirim(topik, "o-1");
        kirim(topik, "o-racun"); // tidak ada record sehat sesudahnya
        await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
        assertThat(akhir(topik + ".DLQ")).isEqualTo(1);
    }

    @Test
    void json_rusak_masuk_dlq_dengan_byte_asli() throws Exception {
        String topik = topikBaru(1), group = groupBaru();
        mulaiKonsumen(topik, group);
        kirimMentah(topik, "k1", "{bukan json");
        kirim(topik, "o-1");
        await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 2);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
        var dlq = baca(topik + ".DLQ", 1);
        assertThat(dlq).hasSize(1);
        assertThat(dlq.get(0).value()).isEqualTo("{bukan json");
    }
}
