package lab.idp.toko;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    public record BuatPelanggan(@NotBlank @Email String email, @NotBlank String nama) {
    }

    public record PelangganResponse(Long id, String email, String nama) {
    }

    private final CustomerRepository customers;

    public CustomerController(CustomerRepository customers) {
        this.customers = customers;
    }

    @PostMapping
    public ResponseEntity<PelangganResponse> buat(@Valid @RequestBody BuatPelanggan req) {
        Customer c = customers.save(new Customer(req.email(), req.nama()));
        return ResponseEntity.created(URI.create("/customers/" + c.getId()))
                .body(new PelangganResponse(c.getId(), c.getEmail(), c.getFullName()));
    }
}
