package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.RepeatedTest;

class TidurTest extends DasarTes {

    @RepeatedTest(20)
    void efek_muncul_setelah_tidur_20_ms() throws Exception {
        String topik = topikBaru(1), group = groupBaru();
        mulaiKonsumen(topik, group);
        kirim(topik, "o-1");
        Thread.sleep(20);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isEqualTo(1);
    }
}
