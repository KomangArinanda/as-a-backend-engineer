package lab.idp.toko;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Akun latihan: header Authorization berisi kunci milik satu pengguna. */
final class Pengguna {
    private static final Map<String, String> KUNCI = Map.of(
            "kunci-rina", "rina", "kunci-budi", "budi", "kunci-kurir", "kurir");

    static String dari(String authorization) {
        String nama = authorization == null ? null : KUNCI.get(authorization);
        if (nama == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return nama;
    }

    private Pengguna() {}
}
