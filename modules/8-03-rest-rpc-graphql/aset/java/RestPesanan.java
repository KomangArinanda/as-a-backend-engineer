package lab.idp.pesanan;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST API yang sudah ada: satu endpoint per resource. Bukan target belajar. */
@RestController
public class RestPesanan {

    public record DetailPesanan(Data.Pesanan pesanan, List<Data.Item> item) {}

    private final Data data;
    private final JdbcClient jdbc;

    public RestPesanan(Data data, JdbcClient jdbc) {
        this.data = data;
        this.jdbc = jdbc;
    }

    @GetMapping("/api/pesanan")
    public List<Data.Pesanan> daftar(@RequestParam long pelangganId) {
        return data.pesananPelanggan(pelangganId);
    }

    @GetMapping("/api/pesanan/{id}")
    public DetailPesanan detail(@PathVariable long id) {
        return new DetailPesanan(data.pesanan(id), data.item(id));
    }

    @GetMapping("/api/pelanggan/{id}")
    public Data.Pelanggan pelanggan(@PathVariable long id) {
        return data.pelanggan(id);
    }

    @GetMapping("/api/produk/{id}")
    public Data.Produk produk(@PathVariable long id) {
        return data.produk(id);
    }

    /** Khusus lab: menambah pesanan untuk pelanggan 1 (tiap pesanan tiga item). */
    @PostMapping("/lab/pesanan")
    public String tambah(@RequestParam int jumlah) {
        for (int n = 0; n < jumlah; n++) {
            long id = jdbc.sql("SELECT max(id) + 1 FROM pesanan").query(Long.class).single();
            jdbc.sql("INSERT INTO pesanan VALUES (?, 1, 'DIBAYAR', 90000, '2026-02-01', 'Jalan Melati 1', '')")
                    .param(id).update();
            for (int i = 0; i < 3; i++) {
                jdbc.sql("INSERT INTO item (pesanan_id, produk_id, qty, harga) VALUES (?, ?, 1, 30000)")
                        .params(id, 1 + (id + i) % 8).update();
            }
        }
        return "pesanan pelanggan 1: "
                + jdbc.sql("SELECT count(*) FROM pesanan WHERE pelanggan_id = 1").query(Long.class).single();
    }
}
