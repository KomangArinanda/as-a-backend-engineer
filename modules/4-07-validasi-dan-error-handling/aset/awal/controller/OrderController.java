package lab.idp.toko.controller;

import java.net.URI;
import lab.idp.toko.dto.CreateOrderRequest;
import lab.idp.toko.dto.OrderResponse;
import lab.idp.toko.dto.OrderSummary;
import lab.idp.toko.dto.PageResponse;
import lab.idp.toko.dto.UbahStatusRequest;
import lab.idp.toko.service.OrderService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<OrderSummary> daftar(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return service.daftar(pageable);
    }

    @GetMapping("/{id}")
    public OrderResponse detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @GetMapping("/nomor/{orderNo}")
    public OrderResponse detailNomor(@PathVariable String orderNo) {
        return service.detailNomor(orderNo);
    }

    @PutMapping("/{id}/status")
    public OrderResponse ubahStatus(@PathVariable Long id, @RequestBody UbahStatusRequest request) {
        return service.ubahStatus(id, request.status());
    }

    @PostMapping
    public ResponseEntity<OrderResponse> buat(@RequestBody CreateOrderRequest request) {
        OrderResponse hasil = service.buat(request);
        return ResponseEntity.created(URI.create("/api/v1/orders/" + hasil.id())).body(hasil);
    }
}
