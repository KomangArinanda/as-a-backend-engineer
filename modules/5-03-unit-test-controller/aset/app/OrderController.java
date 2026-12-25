package lab.idp.toko;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> buat(@Valid @RequestBody BuatOrderRequest req) {
        Order o = service.buat(req);
        return ResponseEntity.created(URI.create("/orders/" + o.id())).body(OrderResponse.dari(o));
    }

    @GetMapping("/{id}")
    public OrderResponse ambil(@PathVariable Long id) {
        return OrderResponse.dari(service.cari(id));
    }

    @PostMapping("/{id}/bayar")
    public OrderResponse bayar(@PathVariable Long id) {
        return OrderResponse.dari(service.bayar(id));
    }
}
