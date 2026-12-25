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
        return dibuat(service.buat(req));
    }

    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(@Valid @RequestBody BuatOrderRequest req) {
        return dibuat(service.checkout(req));
    }

    @GetMapping("/{id}")
    public OrderResponse ambil(@PathVariable Long id) {
        return service.cari(id);
    }

    @PostMapping("/{id}/bayar")
    public OrderResponse bayar(@PathVariable Long id) {
        return service.bayar(id);
    }

    @PostMapping("/{id}/batal")
    public OrderResponse batal(@PathVariable Long id) {
        return service.batal(id);
    }

    public record HasilKadaluarsa(int dibatalkan) {
    }

    @PostMapping("/kadaluarsa")
    public HasilKadaluarsa kadaluarsa() {
        return new HasilKadaluarsa(service.batalkanKadaluarsa());
    }

    private static ResponseEntity<OrderResponse> dibuat(OrderResponse r) {
        return ResponseEntity.created(URI.create("/orders/" + r.id())).body(r);
    }
}
