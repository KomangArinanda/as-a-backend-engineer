package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class PembatalanServiceTest {

    static final Instant SEKARANG = Instant.parse("2026-03-01T10:00:00Z");

    @Test
    void membatalkanSemuaYangDikembalikanRepositoryDanMenghitungnya() {
        var repo = mock(OrderRepository.class);
        var lama = new Order("O-1", new Customer("a@mail.test", "A"), BigDecimal.TEN, SEKARANG.minusSeconds(3 * 86400));
        when(repo.cariBaruSebelum(SEKARANG.minusSeconds(86400))).thenReturn(List.of(lama));
        var service = new PembatalanService(repo, Clock.fixed(SEKARANG, ZoneOffset.UTC));

        var jumlah = service.batalkanKedaluwarsa();

        assertThat(jumlah).isEqualTo(1);
        assertThat(lama.getStatus()).isEqualTo(Order.Status.DIBATALKAN);
    }
}
