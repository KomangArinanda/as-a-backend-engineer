package lab.idp.toko.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lab.idp.toko.entity.Order;
import lab.idp.toko.repository.CustomerRepository;
import lab.idp.toko.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ImporController {

    record ItemImpor(String productName, int quantity, BigDecimal unitPrice) {}

    record OrderImpor(Long customerId, List<ItemImpor> items) {}

    private final OrderRepository orders;
    private final CustomerRepository customers;

    public ImporController(OrderRepository orders, CustomerRepository customers) {
        this.orders = orders;
        this.customers = customers;
    }

    @PostMapping("/api/v1/impor/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public String impor(@RequestBody OrderImpor data) {
        Order order = new Order("IMP-" + UUID.randomUUID().toString().substring(0, 8),
                customers.findById(data.customerId()).orElseThrow());
        for (ItemImpor item : data.items()) {
            order.addItem(item.productName(), item.quantity(), item.unitPrice());
        }
        return orders.save(order).getOrderNo();
    }
}
