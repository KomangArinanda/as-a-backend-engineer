package lab.idp.order.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lab.idp.order.entity.Order;
import lab.idp.order.repository.CustomerRepository;
import lab.idp.order.repository.OrderRepository;
import lab.idp.order.repository.StokRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    public record BuatOrder(Long customerId, String catatan, List<Item> items) {
        public record Item(String produk, int jumlah) {}
    }

    public record Baris(Long id, String orderNo, String customerName, int jumlahItem, BigDecimal total) {}

    public record Halaman(List<Baris> content, int page, int size, long totalElements) {}

    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final StokRepository stok;
    private final AuditService audit;
    private final BigDecimal ongkir;

    OrderService(OrderRepository orders, CustomerRepository customers, StokRepository stok,
            AuditService audit, @Value("${toko.ongkir:0}") BigDecimal ongkir) {
        this.orders = orders;
        this.customers = customers;
        this.stok = stok;
        this.audit = audit;
        this.ongkir = ongkir;
    }

    public Halaman daftar(int page, int size) {
        var hasil = orders.findAll(PageRequest.of(page, size, Sort.by("id")));
        var baris = hasil.map(o -> new Baris(o.getId(), o.getOrderNo(), o.getCustomer().getFullName(),
                o.getItems().size(), o.getTotalAmount()));
        return new Halaman(baris.getContent(), page, size, hasil.getTotalElements());
    }

    public Order detail(Long id) {
        return orders.findDetail(id).orElseThrow();
    }

    @Transactional
    public Long buat(BuatOrder req) throws StokHabisException {
        audit.catat("ORDER_DICOBA", "customer " + req.customerId());

        var order = new Order("ORD-" + UUID.randomUUID().toString().substring(0, 8),
                customers.getReferenceById(req.customerId()), req.catatan(), ongkir);
        orders.save(order);
        for (var item : req.items()) {
            var harga = stok.harga(item.produk());
            if (!stok.kurangi(item.produk(), item.jumlah())) {
                throw new StokHabisException(item.produk());
            }
            order.addItem(item.produk(), item.jumlah(), harga);
        }
        return order.getId();
    }
}
