package lab.idp.toko;

import java.math.BigDecimal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/produk")
public class ProdukController {

    record UbahHarga(BigDecimal harga) {
    }

    private final ProdukService service;

    public ProdukController(ProdukService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public Produk ambil(@PathVariable long id) {
        return service.ambil(id);
    }

    @PutMapping("/{id}/harga")
    public ResponseEntity<Void> ubahHarga(@PathVariable long id, @RequestBody UbahHarga isi) {
        service.ubahHarga(id, isi.harga());
        return ResponseEntity.noContent().build();
    }
}
