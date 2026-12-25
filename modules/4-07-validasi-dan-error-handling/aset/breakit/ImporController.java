package lab.idp.toko.controller;

import lab.idp.toko.dto.CreateOrderRequest;
import lab.idp.toko.dto.OrderResponse;
import lab.idp.toko.service.OrderService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ImporController {

    private final OrderService service;

    public ImporController(OrderService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/impor/orders")
    public OrderResponse impor(@RequestBody CreateOrderRequest request) {
        return service.buat(request);
    }
}
