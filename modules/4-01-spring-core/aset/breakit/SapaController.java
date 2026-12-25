package lab.idp.notifikasi;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SapaController {

    private final LayananSapa layanan;

    public SapaController(LayananSapa layanan) {
        this.layanan = layanan;
    }

    @GetMapping("/sapa")
    public String sapa(@RequestParam String nama, @RequestParam(defaultValue = "0") long jeda)
            throws InterruptedException {
        return layanan.sapa(nama, jeda);
    }
}
