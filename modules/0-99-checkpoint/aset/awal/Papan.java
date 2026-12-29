import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

class Pengumuman {
    String nomor;
    String isi;

    Pengumuman(String nomor, String isi) {
        this.nomor = nomor;
        this.isi = isi;
    }
}

public class Papan {

    static final String BERKAS = "data/pengumuman.txt"
    static final int PORT = 58995;

    // (1) Membaca berkas: satu baris menjadi satu elemen array. Bagian ini tidak perlu diubah.
    static String[] baca() {
        try {
            return Files.readAllLines(Path.of(BERKAS)).toArray(new String[0]);
        } catch (IOException salah) {
            System.out.println("Galat: berkas " + BERKAS + " tidak bisa dibaca.");
            System.out.println("Dicari dari folder: " + System.getProperty("user.dir"));
            System.exit(1);
            return null;
        }
    }

    // (2) Menyusun isi halaman dari daftar baris.
    static String susun(String[] baris) {
        Pengumuman[] daftar = new Pengumuman[baris.length];
        for (int i = 0; i < baris.length; i++) {
            int nomor = i + 1;
            daftar[i] = new Pengumuman(nomor, baris[i]);
        }
        String hasil = "PAPAN PENGUMUMAN\n";
        for (int i = 0; i < daftar.length - 1; i++) {
            hasil = hasil + daftar[i].nomor + ". " + daftar[i].isi + "\n";
        }
        return hasil;
    }

    // (3) Server HTTP, mirip ServerKampus di modul 0-05. Bagian ini tidak perlu diubah.
    public static void main(String[] args) throws IOException {
        String halaman = susun(baca());
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        server.createContext("/", tukar -> {
            boolean ada = tukar.getRequestURI().getPath().equals("/");
            int status = ada ? 200 : 404;
            byte[] data = (ada ? halaman : "Halaman tidak ditemukan.\n").getBytes(StandardCharsets.UTF_8);
            tukar.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            tukar.sendResponseHeaders(status, data.length);
            tukar.getResponseBody().write(data);
            tukar.close();
            System.out.println(tukar.getRequestMethod() + " " + tukar.getRequestURI().getPath() + " -> " + status);
        });
        server.start();
        System.out.println("Papan menyala di 127.0.0.1 port " + PORT + ". Tekan Ctrl+C untuk berhenti.");
    }
}
