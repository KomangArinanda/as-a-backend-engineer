package lab.idp.toko;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
class PesananController {
    private final Data data;
    private final Penyiar penyiar;
    private final AlatLab alat;

    PesananController(Data data, Penyiar penyiar, AlatLab alat) {
        this.data = data;
        this.penyiar = penyiar;
        this.alat = alat;
    }

    @GetMapping("/api/katalog")
    ResponseEntity<List<Map<String, Object>>> katalog() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic())
                .body(List.of(
                        Map.of("nama", "Kopi Arabika", "harga", 85000),
                        Map.of("nama", "Roti Gandum", "harga", 22000)));
    }

    @GetMapping("/api/pesanan/{id}")
    ResponseEntity<Data.Pesanan> lihat(@PathVariable long id,
            @RequestHeader(value = "Authorization", required = false) String kunci) {
        String nama = Pengguna.dari(kunci);
        var pesanan = data.cari(id)
                .filter(p -> p.pemilik().equals(nama))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        // layar pesanan sering dibuka: simpan sebentar supaya cepat
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic())
                .body(pesanan);
    }

    @PostMapping("/api/pesanan")
    ResponseEntity<Map<String, Long>> buat(@RequestHeader(value = "Authorization", required = false) String kunci)
            throws InterruptedException {
        String nama = Pengguna.dari(kunci);
        Thread.sleep(alat.tundaMs);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", data.buat(nama)));
    }

    @PostMapping("/api/pesanan/{id}/status")
    String status(@PathVariable long id, @RequestParam String s,
            @RequestHeader(value = "Authorization", required = false) String kunci) {
        if (!"kurir".equals(Pengguna.dari(kunci))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        data.ubahStatus(id, s);
        penyiar.siarkan("status", id + " " + s);
        return "ok\n";
    }
}
