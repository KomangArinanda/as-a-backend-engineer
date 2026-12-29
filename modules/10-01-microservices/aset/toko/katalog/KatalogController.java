package lab.idp.toko.katalog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class KatalogController {
    private final KatalogApi katalog;

    KatalogController(KatalogApi katalog) {
        this.katalog = katalog;
    }

    @GetMapping("/api/produk/{id}")
    Produk produk(@PathVariable long id) {
        return katalog.produk(id);
    }
}
