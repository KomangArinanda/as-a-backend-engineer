package lab.idp.toko;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import lab.idp.toko.HitungOrder.Item;
import org.junit.jupiter.api.Test;

class HitungOrderLemahTest {

    private final HitungOrder hitung = new HitungOrder();

    @Test
    void totalDihitung() {
        var total = hitung.total(List.of(new Item("A", new BigDecimal("250000.00"), 2)));
        System.out.println("total = " + total);
    }

    @Test
    void totalTidakNull() {
        var total = hitung.total(List.of(new Item("A", new BigDecimal("250000.00"), 2)));
        assertThat(total).isNotNull();
    }

    @Test
    void diskonPositif() {
        var diskon = hitung.diskon(new BigDecimal("500000.00"));
        assertThat(diskon).isNotNegative();
    }

    @Test
    void persenDiskonDiBatas() {
        var persen = hitung.persenDiskon(new BigDecimal("500000.00"));
        assertThat(persen);
    }
}
