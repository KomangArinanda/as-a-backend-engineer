package lab.idp.toko;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
class SesiController {

    // Login tanpa password: lab ini hanya mempelajari tempat penyimpanan sesi
    @PostMapping("/api/login")
    String login(@RequestParam String nama, HttpServletRequest req) {
        req.getSession(true).setAttribute("nama", nama);
        return "masuk sebagai " + nama + "\n";
    }

    @GetMapping("/api/saya")
    ResponseEntity<String> saya(HttpServletRequest req) {
        var sesi = req.getSession(false);
        if (sesi == null || sesi.getAttribute("nama") == null) {
            return ResponseEntity.status(401).body("belum login\n");
        }
        return ResponseEntity.ok("halo " + sesi.getAttribute("nama") + "\n");
    }
}
