package lab.idp.toko.controller;

import java.math.BigDecimal;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lab.idp.toko.entity.Customer;
import lab.idp.toko.entity.Order;
import lab.idp.toko.repository.CustomerRepository;
import lab.idp.toko.repository.OrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Kode awal: SEMUA ada di controller. Jalan, tetapi inilah yang akan kamu rapikan.
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    record ItemBaru(String productName, int quantity, BigDecimal unitPrice) {}

    record OrderBaru(Long customerId, List<ItemBaru> items) {}

    private static final BigDecimal BATAS_ORDER = new BigDecimal("1000000");

    private final OrderRepository orders;
    private final CustomerRepository customers;

    public OrderController(OrderRepository orders, CustomerRepository customers) {
        this.orders = orders;
        this.customers = customers;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Map<String, Object> daftar(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        Page<Order> halaman = orders.findAll(pageable);
        Map<String, Object> hasil = new LinkedHashMap<>();
        hasil.put("content", halaman.getContent().stream().map(this::ringkas).toList());
        hasil.put("page", halaman.getNumber());
        hasil.put("size", halaman.getSize());
        hasil.put("totalElements", halaman.getTotalElements());
        hasil.put("totalPages", halaman.getTotalPages());
        return hasil;
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Map<String, Object> detail(@PathVariable Long id) {
        Order order = orders.findDetail(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return lengkap(order);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Map<String, Object>> buat(@RequestBody OrderBaru request) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Order order = new Order("ORD-" + UUID.randomUUID().toString().substring(0, 8), customer);
        for (ItemBaru item : request.items()) {
            order.addItem(item.productName(), item.quantity(), item.unitPrice());
        }
        if (order.getTotalAmount().compareTo(BATAS_ORDER) > 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT);
        }
        orders.save(order);
        return ResponseEntity.created(URI.create("/api/v1/orders/" + order.getId()))
                .body(lengkap(order));
    }

    private Map<String, Object> ringkas(Order order) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", order.getId());
        m.put("orderNo", order.getOrderNo());
        m.put("customerName", order.getCustomer().getFullName());
        m.put("status", order.getStatus());
        m.put("totalAmount", order.getTotalAmount());
        m.put("createdAt", order.getCreatedAt());
        return m;
    }

    private Map<String, Object> lengkap(Order order) {
        Map<String, Object> m = ringkas(order);
        m.put("items", order.getItems().stream().map(i -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productName", i.getProductName());
            item.put("quantity", i.getQuantity());
            item.put("unitPrice", i.getUnitPrice());
            return item;
        }).toList());
        return m;
    }
}
