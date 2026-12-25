package lab.idp.toko;

import java.time.Clock;
import java.time.Duration;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Membatalkan pesanan BARU yang belum dibayar lebih dari 24 jam. */
@Service
public class PembatalanService {

    static final Duration BATAS_BAYAR = Duration.ofHours(24);

    private final OrderRepository orders;
    private final Clock clock;

    public PembatalanService(OrderRepository orders, Clock clock) {
        this.orders = orders;
        this.clock = clock;
    }

    @Transactional
    public int batalkanKedaluwarsa() {
        var kedaluwarsa = orders.cariBaruSebelum(clock.instant().minus(BATAS_BAYAR));
        kedaluwarsa.forEach(Order::batalkan);
        return kedaluwarsa.size();
    }
}
