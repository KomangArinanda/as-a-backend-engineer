package lab.idp.toko;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ProdukController {

    record Produk(long id, String nama, long harga, long versi) {}

    private final Map<Long, Produk> data = new ConcurrentHashMap<>(Map.of(
            1L, new Produk(1, "Kopi Arabika 250g", 85000, 1),
            2L, new Produk(2, "Teh Hijau 100g", 40000, 1)));

    private final String cacheControl;

    ProdukController(@Value("${toko.cache-control:no-cache}") String cacheControl) {
        this.cacheControl = cacheControl;
    }

    @GetMapping("/produk/{id}")
    ResponseEntity<Produk> lihat(@PathVariable long id) {
        Produk p = data.get(id);
        if (p == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, cacheControl)
                .body(p);
    }

    @PutMapping("/produk/{id}/harga")
    ResponseEntity<Produk> ubahHarga(@PathVariable long id, @RequestParam long nilai) {
        Produk baru = data.computeIfPresent(id,
                (k, p) -> new Produk(p.id(), p.nama(), nilai, p.versi() + 1));
        return baru == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(baru);
    }

    @GetMapping("/lambat")
    String lambat(@RequestParam(defaultValue = "200") long ms) throws InterruptedException {
        Thread.sleep(Math.min(ms, 5000));
        return "selesai";
    }
}
