package lab.idp.toko;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProdukController {

    private final ProdukService service;

    public ProdukController(ProdukService service) {
        this.service = service;
    }

    @GetMapping("/api/produk/{id}")
    public Map<String, Object> ambil(@PathVariable int id) {
        return service.ambil(id);
    }
}
