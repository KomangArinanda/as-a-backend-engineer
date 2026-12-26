package lab.idp.toko;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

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
    @Transactional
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

    private Order ambil(Long id) {
        return orders.findById(id).orElseThrow(() -> new DataTidakDitemukanException("Order", id));
    }

    private Order simpan(BuatOrderRequest req) {
        Customer c = customers.findById(req.customerId())
                .orElseThrow(() -> new DataTidakDitemukanException("Pelanggan", req.customerId()));
        BigDecimal total = req.items().stream()
                .map(i -> i.harga().multiply(BigDecimal.valueOf(i.jumlah())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2);
        String orderNo = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Order o = new Order(orderNo, c, total, Instant.now(clock));
        req.items().forEach(i -> o.addItem(new OrderItem(i.produk(), i.jumlah(), i.harga())));
        return orders.save(o);
    }
}
