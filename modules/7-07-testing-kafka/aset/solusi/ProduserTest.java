package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProduserTest extends DasarTes {

    @Test
    void event_terkirim_dengan_key_dan_isi_yang_benar() throws Exception {
        String topik = topikBaru(3);
        kirim(topik, "o-1");
        var rec = baca(topik, 1);
        assertThat(rec).hasSize(1);
        assertThat(rec.get(0).key()).isEqualTo("o-1");
        assertThat(rec.get(0).value()).contains("\"orderId\":\"o-1\"").contains("\"type\":\"OrderCreated\"");
    }

    @Test
    void key_yang_sama_selalu_di_partisi_yang_sama() throws Exception {
        String topik = topikBaru(3);
        for (int i = 0; i < 3; i++) kirim(topik, "o-1");
        kirim(topik, "o-2");
        var rec = baca(topik, 4);
        assertThat(rec).hasSize(4);
        assertThat(rec.stream().filter(r -> r.key().equals("o-1")).map(r -> r.partition()).distinct()).hasSize(1);
    }

    @Test
    void key_berbeda_tersebar_ke_lebih_dari_satu_partisi() throws Exception {
        String topik = topikBaru(3);
        for (int i = 1; i <= 20; i++) kirim(topik, "o-" + i);
        var rec = baca(topik, 20);
        assertThat(rec).hasSize(20);
        assertThat(rec.stream().map(r -> r.partition()).distinct().count()).isGreaterThan(1);
    }
}
