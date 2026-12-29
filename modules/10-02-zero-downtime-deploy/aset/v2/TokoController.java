package lab.idp.toko;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TokoController {
    private final JdbcClient db;
    private final Pemanasan pemanasan;
    private final Duration lamaProses;
    private final int port;

    TokoController(JdbcClient db, Pemanasan pemanasan,
            @Value("${app.lama-proses}") Duration lamaProses, @Value("${server.port}") int port) {
        this.db = db;
        this.pemanasan = pemanasan;
        this.lamaProses = lamaProses;
        this.port = port;
    }

    @GetMapping("/api/produk/{id}")
    Map<String, Object> produk(@PathVariable long id) {
        pemanasan.wajibSelesai();
        Map<String, Object> hasil = new LinkedHashMap<>(
                db.sql("SELECT id, nama_produk AS nama, harga FROM produk WHERE id = ?").param(id).query().singleRow());
        // feature flag: dibaca dari database pada setiap request
        boolean diskon = db.sql("SELECT aktif FROM fitur WHERE nama = 'diskon'").query(Boolean.class).single();
        if (diskon) {
            hasil.put("hargaDiskon", ((Number) hasil.get("harga")).longValue() * 90 / 100);
        }
        hasil.put("versi", "v2");
        hasil.put("port", port);
        return hasil;
    }

    @PutMapping("/api/produk/{id}/nama")
    void gantiNama(@PathVariable long id, @RequestParam String nama) {
        pemanasan.wajibSelesai();
        db.sql("UPDATE produk SET nama_produk = ? WHERE id = ?").params(nama, id).update();
    }

    @PostMapping("/api/pesanan")
    Map<String, Object> pesan(@RequestParam long produk) throws InterruptedException {
        pemanasan.wajibSelesai();
        Thread.sleep(lamaProses); // meniru pekerjaan yang butuh waktu
        long id = db.sql("INSERT INTO pesanan (produk_id) VALUES (?) RETURNING id")
                .param(produk).query(Long.class).single();
        return Map.of("pesanan", id, "versi", "v2", "port", port);
    }
}
