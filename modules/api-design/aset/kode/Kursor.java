package lab.idp.papan.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import lab.idp.papan.web.PermintaanSalahException;

/** Posisi baris terakhir yang sudah diterima client. Sudah lengkap, tidak perlu diubah. */
public record Kursor(Instant waktu, long id) {

    public String tulis() {
        String mentah = waktu + "|" + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(mentah.getBytes(StandardCharsets.UTF_8));
    }

    public static Kursor baca(String teks) {
        try {
            String[] bagian = new String(Base64.getUrlDecoder().decode(teks), StandardCharsets.UTF_8).split("\\|");
            return new Kursor(Instant.parse(bagian[0]), Long.parseLong(bagian[1]));
        } catch (RuntimeException e) {
            throw new PermintaanSalahException("cursor tidak dikenali");
        }
    }
}
