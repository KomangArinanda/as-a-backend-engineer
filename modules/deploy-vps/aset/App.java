import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

// Aplikasi kecil untuk latihan deploy. Tidak memakai library tambahan.
public class App {
    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/", t -> balas(t, "Halo dari aplikasi\n"));
        // Menampilkan apa yang diterima aplikasi tentang pengirim request.
        server.createContext("/info", t -> balas(t,
                "Host: " + t.getRequestHeaders().getFirst("Host") + "\n"
                + "X-Forwarded-For: " + t.getRequestHeaders().getFirst("X-Forwarded-For") + "\n"
                + "X-Forwarded-Proto: " + t.getRequestHeaders().getFirst("X-Forwarded-Proto") + "\n"
                + "pengirim sambungan: " + t.getRemoteAddress().getAddress().getHostAddress() + "\n"));
        server.createContext("/unggah", t -> {
            int jumlah = t.getRequestBody().readAllBytes().length;
            balas(t, "diterima " + jumlah + " byte\n");
        });
        // Menutup aplikasi dengan rapi, untuk menirukan proses yang berhenti.
        server.createContext("/keluar", t -> {
            balas(t, "aplikasi berhenti\n");
            new Thread(() -> System.exit(0)).start();
        });
        server.start();
        System.out.println("aplikasi mendengarkan di port " + port);
    }

    static void balas(HttpExchange t, String teks) throws IOException {
        byte[] isi = teks.getBytes(StandardCharsets.UTF_8);
        t.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        t.sendResponseHeaders(200, isi.length);
        try (var keluar = t.getResponseBody()) {
            keluar.write(isi);
        }
    }
}
