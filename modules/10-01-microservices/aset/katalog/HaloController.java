package lab.idp.katalog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HaloController {
    @GetMapping("/api/halo")
    String halo() {
        return "halo";
    }
}
