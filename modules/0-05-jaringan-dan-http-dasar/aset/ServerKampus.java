import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

// Server HTTP latihan. Cara pakai: java ServerKampus [port] [alamat]
public class ServerKampus {

    // (1) Daftar halaman: path yang diminta menentukan isi jawaban.
    static String isiUntuk(String path) {
        if (path.equals("/")) {
            return "Halo dari Server Kampus!";
        }
        if (path.equals("/info")) {
            return "Perpustakaan buka pukul 08.00 sampai 16.00.";
        }
        if (path.equals("/rusak")) {
            int pembagi = 0;
            return "Hasil: " + (10 / pembagi); // sengaja gagal, untuk latihan status 500
        }
        return null; // null berarti halaman tidak ada
    }

    // (2) Menyusun response untuk satu request.
    static void layani(HttpExchange tukar) throws IOException {
        String method = tukar.getRequestMethod();
        String path = tukar.getRequestURI().getPath();
        int status = 200;
        String isi;
        try {
            isi = isiUntuk(path);
            if (!method.equals("GET")) {
                status = 405;
                isi = "Server ini hanya melayani GET.";
            } else if (isi == null) {
                status = 404;
                isi = "Halaman tidak ditemukan.";
            }
        } catch (RuntimeException salah) {
            status = 500;
            isi = "Terjadi kesalahan di server.";
            System.out.println("Kesalahan: " + salah);
        }
        byte[] data = (isi + "\n").getBytes(StandardCharsets.UTF_8);
        tukar.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        boolean tanpaIsi = method.equals("HEAD");
        tukar.sendResponseHeaders(status, tanpaIsi ? -1 : data.length);
        if (!tanpaIsi) {
            tukar.getResponseBody().write(data);
        }
        tukar.close();
        System.out.println(method + " " + path + " -> " + status);
    }

    // (3) Menyalakan server di alamat dan port tertentu.
    public static void main(String[] args) throws IOException {
        int port = 58105;
        String alamat = "127.0.0.1";
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }
        if (args.length > 1) {
            alamat = args[1];
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(alamat, port), 0);
        server.createContext("/", ServerKampus::layani);
        server.start();
        System.out.println("Server menyala di " + alamat + " port " + port + ". Tekan Ctrl+C untuk berhenti.");
    }
}
