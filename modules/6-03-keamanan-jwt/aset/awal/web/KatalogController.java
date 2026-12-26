package lab.idp.toko.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Data publik: boleh dibaca tanpa login. */
@RestController
class KatalogController {

    @GetMapping("/api/v1/katalog")
    List<String> katalog() {
        return List.of("Kopi Susu", "Teh Tarik", "Roti Bakar");
    }
}
