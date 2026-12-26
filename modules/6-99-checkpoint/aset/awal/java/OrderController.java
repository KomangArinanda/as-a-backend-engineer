package lab.idp.order;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OrderController {

    public record OrderBaru(long total, String email, String nomorKartu) {}

    private final OrderService orders;
    private final Path uploadDir;

    public OrderController(OrderService orders, @Value("${app.upload-dir}") String uploadDir) {
        this.orders = orders;
        this.uploadDir = Path.of(uploadDir);
    }

    @GetMapping("/ping")
    public String ping() {
        return "pong";
    }

    @GetMapping("/orders/{id}")
    public Map<String, Object> satu(@PathVariable long id) {
        return orders.cari(id);
    }

    @PostMapping("/orders")
    public ResponseEntity<Map<String, Object>> buat(@RequestBody OrderBaru baru,
                                                    @AuthenticationPrincipal Jwt jwt) {
        long id = orders.buat(jwt.getSubject(), baru);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @PostMapping("/orders/{id}/bayar")
    public ResponseEntity<Map<String, Object>> bayar(@PathVariable long id) {
        return ResponseEntity.ok(Map.of("id", id, "status", orders.bayar(id)));
    }

    @PostMapping("/orders/{id}/bukti")
    public ResponseEntity<Map<String, Object>> bukti(@PathVariable long id,
                                                     @RequestParam("file") MultipartFile file)
            throws IOException {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "berkas kosong");
        }
        Files.createDirectories(uploadDir);
        Path tujuan = uploadDir.resolve(file.getOriginalFilename());
        try (var in = file.getInputStream()) {
            Files.copy(in, tujuan);
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("berkas", tujuan.getFileName().toString()));
    }
}
