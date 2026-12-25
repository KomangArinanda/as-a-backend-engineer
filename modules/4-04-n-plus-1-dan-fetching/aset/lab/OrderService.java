package lab.idp.toko;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Kode awal lab: hasilnya benar, jumlah query-nya boros. Signature method dan record jangan diubah. */
@Service
@Transactional(readOnly = true)
public class OrderService {

    public record Baris(String orderNo, String pelanggan, int jumlahItem) {}

    public record Ringkas(String orderNo, String pelanggan, BigDecimal total) {}

    private final OrderRepository orders;

    OrderService(OrderRepository orders) { this.orders = orders; }

    /** S1: semua order, urut id. */
    public List<Baris> daftar() {
        return orders.findAll(Sort.by("id")).stream().map(this::baris).toList();
    }

    /** S2: order dengan status tertentu, urut id. */
    public List<Baris> berstatus(String status) {
        return orders.findByStatus(status).stream()
                .sorted(Comparator.comparing(Order::getId))
                .map(this::baris).toList();
    }

    /** S3: satu halaman, urut id (nomor halaman mulai dari 0). */
    public List<Baris> halaman(int nomor, int ukuran) {
        return orders.findAll(PageRequest.of(nomor, ukuran, Sort.by("id")))
                .map(this::baris).getContent();
    }

    /** S4: ringkasan untuk laporan, urut id. */
    public List<Ringkas> ringkasan() {
        return orders.findAll(Sort.by("id")).stream()
                .map(o -> new Ringkas(o.getOrderNo(), o.getCustomer().getFullName(), o.getTotalAmount()))
                .toList();
    }

    private Baris baris(Order o) {
        return new Baris(o.getOrderNo(), o.getCustomer().getFullName(), o.getItems().size());
    }
}
