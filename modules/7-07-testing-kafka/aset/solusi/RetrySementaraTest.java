package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"lab.retry=dlq", "lab.gagal-order=o-sementara", "lab.gagal-sampai=2", "lab.backoff-awal-ms=100", "lab.backoff-total-ms=1000"})
class RetrySementaraTest extends DasarTes {

    @Test
    void kegagalan_sementara_berhasil_pada_percobaan_ketiga_tanpa_dlq() throws Exception {
        String topik = topikBaru(1), group = groupBaru();
        mulaiKonsumen(topik, group);
        kirim(topik, "o-sementara");
        await().atMost(Duration.ofSeconds(20)).until(() -> terkomit(group, topik) == 1);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
        assertThat(akhir(topik + ".DLQ")).isZero();
    }
}
