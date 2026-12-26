package lab.idp.toko;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    /** Subtotal dari batas ini ke atas mendapat potongan 10 persen. */
    static final BigDecimal BATAS_DISKON = new BigDecimal("500000");
    static final BigDecimal POTONGAN = new BigDecimal("0.10");
    static final Duration BATAS_KADALUARSA = Duration.ofHours(24);

    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final PaymentClient payment;
    private final Clock clock;

    public OrderService(OrderRepository orders, CustomerRepository customers, PaymentClient payment, Clock clock) {
        this.orders = orders;
        this.customers = customers;
        this.payment = payment;
        this.clock = clock;
    }

    /** Simpan order BARU tanpa membayar. */
    @Transactional
    public OrderResponse buat(BuatOrderRequest req) {
        return OrderResponse.dari(simpan(req));
    }

    /**
     * Simpan lalu bayar dalam SATU transaksi. Pembayaran gagal melempar exception, transaksi
     * di-rollback, dan tidak ada order tersisa. Konsekuensinya: koneksi DB tertahan selama
     * panggilan HTTP (paling lama timeout kali percobaan).
     */
    @Transactional(noRollbackFor = PembayaranGagalException.class)
    public OrderResponse checkout(BuatOrderRequest req) {
        Order o = simpan(req);
        o.tandaiDibayar(payment.tagih(o.getOrderNo(), o.getTotalAmount()));
        return OrderResponse.dari(o);
    }

    @Transactional(readOnly = true)
    public OrderResponse cari(Long id) {
        return OrderResponse.dari(ambil(id));
    }

    /** Bayar order BARU yang sudah ada. Gagal bayar: status tetap BARU. */
    @Transactional
    public OrderResponse bayar(Long id) {
        Order o = ambil(id);
        if (o.getStatus() != Order.Status.BARU) {
            throw new StatusTidakValidException(o.getStatus());
        }
        o.tandaiDibayar(payment.tagih(o.getOrderNo(), o.getTotalAmount()));
        return OrderResponse.dari(o);
    }

    /** Batalkan order BARU atau DIBAYAR. Order yang sudah dibatalkan tidak bisa dibatalkan lagi. */
    @Transactional
    public OrderResponse batal(Long id) {
        Order o = ambil(id);
        if (o.getStatus() == Order.Status.DIBATALKAN) {
            throw new StatusTidakValidException("Order sudah dibatalkan");
        }
        o.batalkan();
        return OrderResponse.dari(o);
    }

    /** Batalkan order BARU yang lebih tua dari 24 jam. Mengembalikan jumlah yang dibatalkan. */
    @Transactional
    public int batalkanKadaluarsa() {
        List<Order> lama = orders.cariBaruSebelum(Instant.now(clock).minus(BATAS_KADALUARSA));
        lama.forEach(Order::batalkan);
        return lama.size();
    }

    static BigDecimal hitungTotal(BigDecimal subtotal) {
        if (subtotal.compareTo(BATAS_DISKON) > 0) {
            subtotal = subtotal.subtract(subtotal.multiply(POTONGAN));
        }
        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    private Order ambil(Long id) {
        return orders.findById(id).orElseThrow(() -> new DataTidakDitemukanException("Order", id));
    }

    private Order simpan(BuatOrderRequest req) {
        Customer c = customers.findById(req.customerId())
                .orElseThrow(() -> new DataTidakDitemukanException("Pelanggan", req.customerId()));
        BigDecimal total = hitungTotal(req.items().stream()
                .map(i -> i.harga().multiply(BigDecimal.valueOf(i.jumlah())))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        String orderNo = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Order o = new Order(orderNo, c, total, Instant.now(clock));
        req.items().forEach(i -> o.addItem(new OrderItem(i.produk(), i.jumlah(), i.harga())));
        return orders.save(o);
    }
}
