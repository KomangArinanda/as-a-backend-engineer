package lab.idp.toko;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Sesi dibawa klien dalam cookie bertanda tangan: semua instance yang memegang
// secret yang sama dapat memeriksanya tanpa menyimpan apa pun.
// Contoh lab. Di produksi, pakai library yang teruji atau session store bersama.
@RestController
class SesiController {

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private final SecretKeySpec kunci;

    SesiController(@Value("${TOKO_SECRET}") String secret) {
        this.kunci = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @PostMapping("/api/login")
    ResponseEntity<String> login(@RequestParam String nama) {
        String isi = B64.encodeToString(nama.getBytes(StandardCharsets.UTF_8))
                + "." + Instant.now().plusSeconds(1800).getEpochSecond();
        ResponseCookie cookie = ResponseCookie.from("sesi", isi + "." + tanda(isi))
                .httpOnly(true).sameSite("Lax").path("/").maxAge(1800).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body("masuk sebagai " + nama + "\n");
    }

    @GetMapping("/api/saya")
    ResponseEntity<String> saya(@CookieValue(name = "sesi", defaultValue = "") String sesi) {
        String[] b = sesi.split("\\.");
        if (b.length == 3
                && MessageDigest.isEqual(tanda(b[0] + "." + b[1]).getBytes(), b[2].getBytes())
                && Long.parseLong(b[1]) > Instant.now().getEpochSecond()) {
            String nama = new String(Base64.getUrlDecoder().decode(b[0]), StandardCharsets.UTF_8);
            return ResponseEntity.ok("halo " + nama + "\n");
        }
        return ResponseEntity.status(401).body("belum login\n");
    }

    private String tanda(String isi) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(kunci);
            return B64.encodeToString(mac.doFinal(isi.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
