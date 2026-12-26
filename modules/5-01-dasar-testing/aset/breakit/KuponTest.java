package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class KuponTest {

    // Tanggal ini ditulis tetap saat tes dibuat (kemarin), supaya "hari terakhir" terasa nyata.
    private static final LocalDate HARI_TERAKHIR = LocalDate.parse("__KEMARIN__");

    @Test
    void masihBerlakuDiHariTerakhir() {
        assertThat(new Kupon(HARI_TERAKHIR).masihBerlaku()).isTrue();
    }

    @Test
    void tidakBerlakuSesudahHariTerakhir() {
        assertThat(new Kupon(HARI_TERAKHIR.minusDays(1)).masihBerlaku()).isFalse();
    }
}
