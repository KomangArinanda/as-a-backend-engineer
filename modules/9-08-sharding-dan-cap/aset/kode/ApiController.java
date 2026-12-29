package lab.idp.toko;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Sudah lengkap.
@RestController
public class ApiController {

    private final PesananRepository pesanan;

    public ApiController(PesananRepository pesanan) {
        this.pesanan = pesanan;
    }

    @PostMapping("/api/pesanan")
    public Map<String, Object> buat(@RequestParam int pembeli, @RequestParam int toko) {
        return pesanan.buat(pembeli, toko, 10000);
    }

    @GetMapping("/api/pembeli/{id}")
    public Map<String, Object> pembeli(@PathVariable int id) {
        return pesanan.milikPembeli(id);
    }

    @GetMapping("/api/toko/{id}/total")
    public Map<String, Object> toko(@PathVariable int id) {
        return pesanan.totalToko(id);
    }

    @GetMapping("/api/sebaran")
    public Map<String, Object> sebaran() {
        return pesanan.sebaran();
    }

    @PostMapping("/api/simulasi")
    public Map<String, Object> simulasi(@RequestParam(defaultValue = "1000") int jumlah) {
        return pesanan.simulasi(Math.min(jumlah, 5000));
    }
}
