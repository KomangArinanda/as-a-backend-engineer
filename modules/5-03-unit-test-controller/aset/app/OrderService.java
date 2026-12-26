package lab.idp.toko;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

/** Penyimpanan di memori supaya modul ini tidak butuh database. */
@Service
public class OrderService {

    private final Map<Long, Order> data = new ConcurrentHashMap<>();
    private final AtomicLong urutan = new AtomicLong(100);
    private final PaymentClient payment;
    private final Clock clock;

    public OrderService(PaymentClient payment) {
        this.payment = payment;
        this.clock = Clock.systemUTC();
    }

    public Order buat(BuatOrderRequest req) {
        BigDecimal total = req.items().stream()
                .map(i -> i.harga().multiply(BigDecimal.valueOf(i.jumlah())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2);
        Long id = urutan.incrementAndGet();
        Order o = new Order(id, req.customerId(), StatusOrder.BARU, req.items(), total,
                Instant.now(clock), "dibuat lewat API, jangan tampilkan ke pelanggan");
        data.put(id, o);
        return o;
    }

    public Order cari(Long id) {
        Order o = data.get(id);
        if (o == null) {
            throw new OrderTidakDitemukanException(id);
        }
        return o;
    }

    public Order bayar(Long id) {
        Order o = cari(id);
        if (o.status() != StatusOrder.BARU) {
            throw new StatusTidakValidException(o.status(), StatusOrder.DIBAYAR);
        }
        payment.tagih(id, o.total());
        Order baru = o.denganStatus(StatusOrder.DIBAYAR);
        data.put(id, baru);
        return baru;
    }
}
