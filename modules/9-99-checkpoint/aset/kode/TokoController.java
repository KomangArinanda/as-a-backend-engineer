package lab.idp.toko;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TokoController {

    private final ProdukService produk;
    private final PesananService pesanan;
    private final VoucherService voucher;
    private final Pembayaran pembayaran;

    public TokoController(ProdukService produk, PesananService pesanan,
                          VoucherService voucher, Pembayaran pembayaran) {
        this.produk = produk;
        this.pesanan = pesanan;
        this.voucher = voucher;
        this.pembayaran = pembayaran;
    }

    @GetMapping(value = "/api/produk/{id}", produces = "application/json")
    public String halaman(@PathVariable("id") int id) {
        return produk.halaman(id);
    }

    @GetMapping("/api/produk/{id}/stok")
    public Map<String, Object> stok(@PathVariable("id") int id) {
        return Map.of("stok", pesanan.stok(id));
    }

    @PostMapping("/api/pesanan")
    public Map<String, Object> pesan(@RequestHeader("X-User") String pembeli, @RequestParam("produk") int id) {
        return Map.of("id", pesanan.pesan(pembeli, id));
    }

    @GetMapping("/api/pesanan")
    public Map<String, Object> milik(@RequestHeader("X-User") String pembeli) {
        return pesanan.milik(pembeli);
    }

    @PostMapping("/api/voucher")
    public ResponseEntity<String> klaim(@RequestHeader("X-User") String pembeli) {
        return voucher.klaim(pembeli)
                ? ResponseEntity.ok("berhasil")
                : ResponseEntity.status(429).body("jatah habis");
    }

    @GetMapping("/api/laporan")
    public Map<String, Object> laporan() {
        return pesanan.laporan();
    }

    // Alat admin untuk latihan.
    @PostMapping("/admin/harga/{id}")
    public void harga(@PathVariable("id") int id, @RequestParam("harga") int harga) {
        produk.ubahHarga(id, harga);
    }

    @PostMapping("/admin/rekap")
    public String rekap(@RequestParam("tanggal") String tanggal) {
        return pesanan.rekap(tanggal);
    }

    @PostMapping("/admin/bayar")
    public void bayar(@RequestParam("ms") long ms) {
        pembayaran.atur(ms);
    }
}
