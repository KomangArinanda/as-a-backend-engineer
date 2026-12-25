package lab.idp.toko.controller;

import lab.idp.toko.entity.Order;
import lab.idp.toko.repository.OrderRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CetakController {

    private final OrderRepository orders;

    public CetakController(OrderRepository orders) {
        this.orders = orders;
    }

    @GetMapping("/api/v1/cetak/orders/{id}")
    public Order cetak(@PathVariable Long id) {
        return orders.findDetail(id).orElseThrow();
    }
}
