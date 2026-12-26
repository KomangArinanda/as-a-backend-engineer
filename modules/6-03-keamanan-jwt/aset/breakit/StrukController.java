package lab.idp.toko.order;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Fitur "cetak struk" dari rekan. */
@RestController
class StrukController {

    private final OrderRepository repo;

    StrukController(OrderRepository repo) {
        this.repo = repo;
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/api/v1/orders/{id}/struk")
    String struk(@PathVariable long id) {
        Order o = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "order tidak ada"));
        return "order " + o.id() + " | pelanggan " + o.customerId() + " | " + o.item() + " | " + o.total();
    }
}
