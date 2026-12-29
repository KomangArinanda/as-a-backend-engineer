package lab.idp.toko;

import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
class TokoController {

    private volatile long tundaMs = 0;
    private volatile boolean sakit = false;

    @GetMapping("/api/produk/{id}")
    ResponseEntity<Map<String, Object>> produk(@PathVariable long id) throws InterruptedException {
        Thread.sleep(tundaMs);
        if (sakit) {
            return ResponseEntity.status(503).build();
        }
        return ResponseEntity.ok(Map.of("id", id, "nama", "Kopi Arabika 250g", "harga", 85000));
    }

    @PostMapping("/api/ulasan")
    Map<String, Object> ulasan(@RequestBody String isi) {
        return Map.of("panjang", isi.length());
    }

    // data milik satu pengguna, dikenali dari header Authorization (contoh lab)
    @GetMapping("/api/akun")
    Map<String, String> akun(@RequestHeader(value = "Authorization", defaultValue = "tamu") String token) {
        return Map.of("pemilik", token);
    }

    // header yang benar-benar diterima aplikasi
    @GetMapping("/api/info")
    Map<String, String> info(HttpServletRequest req) {
        Map<String, String> m = new LinkedHashMap<>();
        for (String h : new String[] {"Host", "X-Real-IP", "X-Forwarded-For", "X-Request-Id", "X-User"}) {
            m.put(h, String.valueOf(req.getHeader(h)));
        }
        return m;
    }

    // Alat lab: hanya dipanggil langsung ke port instance, bukan lewat gateway
    @PostMapping("/admin/tunda")
    String tunda(@RequestParam long ms) {
        tundaMs = Math.max(0, Math.min(ms, 5000));
        return "tunda " + tundaMs + " ms\n";
    }

    @PostMapping("/admin/sakit")
    String sakit(@RequestParam boolean nyala) {
        sakit = nyala;
        return "sakit " + sakit + "\n";
    }

    @PostMapping("/admin/mati")
    String mati() {
        new Thread(() -> {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            Runtime.getRuntime().halt(1);
        }).start();
        return "proses akan mati\n";
    }
}
