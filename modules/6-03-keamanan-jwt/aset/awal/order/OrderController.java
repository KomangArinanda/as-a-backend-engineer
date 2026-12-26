package lab.idp.toko.order;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Kode awal: belum tahu siapa pemanggilnya. */
@RestController
@RequestMapping("/api/v1/orders")
class OrderController {

    record BuatOrder(@NotNull @Positive Long customerId, @NotBlank String item,
            @NotNull @Positive BigDecimal total) {}

    private final OrderRepository repo;

    OrderController(OrderRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    List<Order> daftar() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    Order satu(@PathVariable long id) {
        return repo.findById(id).orElseThrow(OrderController::tidakAda);
    }

    @PostMapping
    ResponseEntity<Order> buat(@Valid @RequestBody BuatOrder r) {
        Order o = repo.buat(r.customerId(), r.item(), r.total());
        return ResponseEntity.created(URI.create("/api/v1/orders/" + o.id())).body(o);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void hapus(@PathVariable long id) {
        if (!repo.hapus(id)) {
            throw tidakAda();
        }
    }

    private static ResponseStatusException tidakAda() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "order tidak ada");
    }
}
