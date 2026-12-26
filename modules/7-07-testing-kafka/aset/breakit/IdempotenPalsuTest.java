package lab.idp.checkout;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Versi "dirapikan" dari IdempotenTest. Dipakai Break-it 1: ganti IdempotenTest.java dengan berkas ini (nama kelas diubah ke IdempotenTest). */
class IdempotenPalsuTest extends DasarTes {

    @Test
    void event_ganda_menghasilkan_satu_efek() throws Exception {
        String topik = topikBaru(1), group = groupBaru();
        mulaiKonsumen("order-events", group);
        kirim(topik, "o-1");
        kirim(topik, "o-1");
        Thread.sleep(1000);
        assertThat(baris("SELECT count(*) FROM fulfillment")).isLessThanOrEqualTo(1);
    }
}
