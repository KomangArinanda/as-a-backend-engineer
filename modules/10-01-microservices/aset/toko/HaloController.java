package lab.idp.toko;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tidak memakai database dan tidak memanggil siapa pun. */
@RestController
class HaloController {
    @GetMapping("/api/halo")
    String halo() {
        return "halo";
    }
}
