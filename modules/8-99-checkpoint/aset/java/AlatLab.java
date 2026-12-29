package lab.idp.toko;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Alat perawatan: membuat satu instance sakit atau lambat. */
@RestController
class AlatLab {
    volatile boolean sakit = false;
    volatile long tundaMs = 0;

    @PostMapping("/admin/sakit")
    String sakit(@RequestParam boolean nyala) {
        sakit = nyala;
        return "sakit " + sakit + "\n";
    }

    @PostMapping("/admin/tunda")
    String tunda(@RequestParam long ms) {
        tundaMs = Math.max(0, Math.min(ms, 5000));
        return "tunda " + tundaMs + " ms\n";
    }
}
