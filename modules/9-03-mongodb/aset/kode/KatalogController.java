package lab.idp.katalog;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Sudah lengkap. Yang Anda isi adalah KatalogService. */
@RestController
@RequestMapping("/api")
public class KatalogController {
  private final KatalogService service;

  public KatalogController(KatalogService service) {
    this.service = service;
  }

  @GetMapping("/produk/{id}")
  public DetailProduk detail(@PathVariable int id) {
    return service.detail(id);
  }

  @GetMapping("/produk")
  public List<Produk> cari(@RequestParam String kategori, @RequestParam long maksHarga) {
    return service.cari(kategori, maksHarga);
  }

  @PostMapping("/produk/{id}/ulasan")
  @ResponseStatus(HttpStatus.CREATED)
  public Ulasan tambahUlasan(@PathVariable int id, @RequestBody UlasanBaru baru) {
    return service.tambahUlasan(id, baru);
  }

  @GetMapping("/laporan/kategori")
  public List<RingkasanKategori> laporan() {
    return service.ringkasan();
  }
}
