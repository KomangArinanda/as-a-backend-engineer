// Tiruan penyedia login untuk belajar. Bukan untuk dipakai sungguhan.
// Jalankan: java -Xmx64m TiruanOAuth.java   (port 8651, berhenti dengan Ctrl+C)
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TiruanOAuth {
    static final String CLIENT = "aplikasi-buku";
    static final String KEMBALI = "http://localhost:9999/callback";
    static final Map<String, Map<String, String>> CODE = new HashMap<>();
    static final Map<String, String> TOKEN = new HashMap<>();

    public static void main(String[] args) throws IOException {
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 8651), 0);
        s.createContext("/authorize", TiruanOAuth::authorize);
        s.createContext("/token", TiruanOAuth::token);
        s.createContext("/userinfo", TiruanOAuth::userinfo);
        s.start();
        System.out.println("tiruan OAuth siap di http://localhost:8651");
    }

    // Di layanan asli, di sini pengguna login dan menekan tombol "Izinkan".
    static void authorize(HttpExchange x) throws IOException {
        Map<String, String> q = urai(x.getRequestURI().getRawQuery());
        if (!CLIENT.equals(q.get("client_id")) || !KEMBALI.equals(q.get("redirect_uri"))) {
            jawab(x, 400, "{\"error\":\"client atau redirect_uri tidak terdaftar\"}");
            return;
        }
        String code = UUID.randomUUID().toString();
        CODE.put(code, q);
        x.getResponseHeaders().add("Location", KEMBALI + "?code=" + code + "&state=" + q.getOrDefault("state", ""));
        x.sendResponseHeaders(302, -1);
        x.close();
    }

    static void token(HttpExchange x) throws IOException {
        Map<String, String> f = urai(new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        Map<String, String> asal = CODE.remove(f.getOrDefault("code", "")); // code hanya sekali pakai
        if (asal == null || !asal.get("redirect_uri").equals(f.get("redirect_uri"))) {
            jawab(x, 400, "{\"error\":\"invalid_grant\"}");
            return;
        }
        String tantangan = asal.get("code_challenge");
        if (tantangan != null && !tantangan.equals(s256(f.getOrDefault("code_verifier", "")))) {
            jawab(x, 400, "{\"error\":\"invalid_grant\",\"sebab\":\"code_verifier tidak cocok\"}");
            return;
        }
        String token = UUID.randomUUID().toString();
        TOKEN.put(token, "sari@contoh.test");
        jawab(x, 200, "{\"access_token\":\"" + token + "\",\"token_type\":\"Bearer\",\"expires_in\":300}");
    }

    static void userinfo(HttpExchange x) throws IOException {
        String h = x.getRequestHeaders().getFirst("Authorization");
        String email = h != null && h.startsWith("Bearer ") ? TOKEN.get(h.substring(7)) : null;
        if (email == null) {
            jawab(x, 401, "{\"error\":\"invalid_token\"}");
            return;
        }
        jawab(x, 200, "{\"sub\":\"1001\",\"email\":\"" + email + "\"}");
    }

    static String s256(String verifier) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(h);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static Map<String, String> urai(String s) {
        Map<String, String> m = new HashMap<>();
        if (s == null) return m;
        for (String p : s.split("&")) {
            int i = p.indexOf('=');
            if (i > 0) m.put(p.substring(0, i), URLDecoder.decode(p.substring(i + 1), StandardCharsets.UTF_8));
        }
        return m;
    }

    static void jawab(HttpExchange x, int status, String json) throws IOException {
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().add("Content-Type", "application/json");
        x.sendResponseHeaders(status, b.length);
        x.getResponseBody().write(b);
        x.close();
    }
}
