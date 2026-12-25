package lab.idp.toko.checkout;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lab.idp.toko.entity.Order;
import lab.idp.toko.repository.CustomerRepository;
import lab.idp.toko.repository.OrderRepository;
import lab.idp.toko.repository.StokRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// Kode awal: "jalan di laptop saya". Belum ada satu pun keputusan soal transaksi.
@Service
public class CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);
    private static final BigDecimal BATAS = new BigDecimal("1000000");

    private final CustomerRepository customers;
    private final OrderRepository orders;
    private final StokRepository stok;
    private final AuditLogService audit;
    private final PoinService poin;

    CheckoutService(CustomerRepository customers, OrderRepository orders, StokRepository stok,
            AuditLogService audit, PoinService poin) {
        this.customers = customers;
        this.orders = orders;
        this.stok = stok;
        this.audit = audit;
        this.poin = poin;
    }

    public Long checkout(CheckoutRequest req) throws StokHabisException {
        audit.catat("CHECKOUT_DICOBA", "customer " + req.customerId());

        Order order = new Order("ORD-" + UUID.randomUUID().toString().substring(0, 8),
                customers.getReferenceById(req.customerId()));
        orders.save(order);
        for (CheckoutRequest.Item item : req.items()) {
            if (!stok.kurangi(item.produk(), item.jumlah())) {
                throw new StokHabisException(item.produk());
            }
            order.addItem(item.produk(), item.jumlah(), item.harga());
            orders.save(order);
        }
        // Pura-pura memanggil pembayaran.
        if (order.getTotalAmount().compareTo(BATAS) > 0) {
            throw new PembayaranDitolakException("di atas limit kartu");
        }
        try {
            poin.tambah(req.customerId(), order.getTotalAmount());
        } catch (RuntimeException e) {
            log.warn("poin gagal, order tetap jalan: {}", e.getMessage());
        }
        return order.getId();
    }

    // Tiap pesanan berdiri sendiri: satu gagal tidak boleh membatalkan yang lain.
    public Hasil checkoutBanyak(List<CheckoutRequest> daftar) {
        int berhasil = 0;
        for (CheckoutRequest req : daftar) {
            try {
                checkout(req);
                berhasil++;
            } catch (StokHabisException | RuntimeException e) {
                log.warn("satu pesanan gagal: {}", e.getMessage());
            }
        }
        return new Hasil(berhasil, daftar.size() - berhasil);
    }

    public record Hasil(int berhasil, int gagal) {}
}
