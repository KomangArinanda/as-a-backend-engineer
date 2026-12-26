package lab.idp.toko.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

/** Penyimpanan di memori, supaya lab fokus ke keamanan. Isinya kembali ke awal tiap restart. */
@Repository
public class OrderRepository {

    private final Map<Long, Order> data = new ConcurrentSkipListMap<>();
    private final AtomicLong urutan = new AtomicLong(200);

    OrderRepository() {
        simpan(new Order(101, 1, "Kopi Susu", new BigDecimal("18000")));
        simpan(new Order(102, 2, "Teh Tarik", new BigDecimal("15000")));
        simpan(new Order(103, 2, "Roti Bakar", new BigDecimal("22000")));
    }

    public Order buat(long customerId, String item, BigDecimal total) {
        return simpan(new Order(urutan.incrementAndGet(), customerId, item, total));
    }

    public Optional<Order> findById(long id) {
        return Optional.ofNullable(data.get(id));
    }

    public Optional<Order> findByIdAndCustomerId(long id, long customerId) {
        return findById(id).filter(o -> o.customerId() == customerId);
    }

    public List<Order> findAll() {
        return List.copyOf(data.values());
    }

    public List<Order> findByCustomerId(long customerId) {
        return data.values().stream().filter(o -> o.customerId() == customerId).toList();
    }

    public boolean hapus(long id) {
        return data.remove(id) != null;
    }

    private Order simpan(Order o) {
        data.put(o.id(), o);
        return o;
    }
}
