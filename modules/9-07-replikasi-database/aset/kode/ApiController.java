package lab.idp.toko;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApiController {

    private final PesananRepository pesanan;

    public ApiController(PesananRepository pesanan) {
        this.pesanan = pesanan;
    }

    @GetMapping("/api/menu")
    public Map<String, Object> menu() {
        return pesanan.menu();
    }

    @PostMapping("/api/pesanan")
    public Map<String, Object> buat(@RequestParam String pemesan, @RequestParam int menu) {
        return Map.of("id", pesanan.buat(pemesan, menu));
    }

    @GetMapping("/api/pesanan/{id}")
    public Map<String, Object> satu(@PathVariable int id) {
        return pesanan.satu(id);
    }
}
