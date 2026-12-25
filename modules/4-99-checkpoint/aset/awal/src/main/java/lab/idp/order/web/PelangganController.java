package lab.idp.order.web;

import lab.idp.order.service.RingkasanService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PelangganController {

    private final RingkasanService service;

    PelangganController(RingkasanService service) {
        this.service = service;
    }

    @GetMapping("/api/pelanggan/{id}/ringkasan")
    RingkasanService.Ringkasan ringkasan(@PathVariable Long id) {
        return service.ringkas(id);
    }
}
